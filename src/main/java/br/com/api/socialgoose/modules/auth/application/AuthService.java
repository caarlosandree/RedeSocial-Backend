package br.com.api.socialgoose.modules.auth.application;

import br.com.api.socialgoose.config.SecurityUser;
import br.com.api.socialgoose.modules.audit.application.AuditService;
import br.com.api.socialgoose.modules.auth.api.dto.*;
import br.com.api.socialgoose.modules.auth.domain.RefreshToken;
import br.com.api.socialgoose.modules.auth.domain.Role;
import br.com.api.socialgoose.modules.auth.infrastructure.*;
import br.com.api.socialgoose.modules.messaging.application.AuthEventPublisher;
import br.com.api.socialgoose.modules.user.domain.User;
import br.com.api.socialgoose.modules.user.infrastructure.UserRepository;
import br.com.api.socialgoose.shared.ResourceNotFoundException;
import java.net.InetAddress;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashSet;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final RedisTokenService redisTokenService;
    private final AuditService auditService;
    private final AuthEventPublisher eventPublisher;

    @Value("${app.security.jwt.access-token-expiration:900000}")
    private long accessTokenExpirationMs;

    @Value("${app.security.rate-limiting.login-max-requests:5}")
    private int loginMaxRequests;

    @Value("${app.security.rate-limiting.login-window-seconds:60}")
    private int loginWindowSeconds;

    @Value("${app.security.brute-force.max-failed-attempts:5}")
    private int bruteForceMaxAttempts;

    @Value("${app.security.brute-force.lockout-duration-minutes:30}")
    private int lockoutDurationMinutes;

    @Transactional
    public TokenResponse register(RegisterRequest request, String ipAddress, String userAgent) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        Role userRole = roleRepository.findByName("USER")
            .orElseThrow(() -> new ResourceNotFoundException("Role", "name", "USER"));

        User user = User.builder()
            .username(request.getUsername())
            .email(request.getEmail())
            .passwordHash(passwordEncoder.encode(request.getPassword()))
            .fullName(request.getFullName())
            .roles(new HashSet<>())
            .active(true)
            .verified(false)
            .build();
        user.getRoles().add(userRole);

        userRepository.save(user);
        log.info("User registered: {}", user.getEmail());

        eventPublisher.publishUserRegistered(user);
        auditService.logAuthEvent("auth.user.registered", "AUTH", user.getUuid(), "user", "REGISTER", "SUCCESS", ipAddress, userAgent);

        return authenticateAndGenerateTokens(
            new LoginRequest(request.getEmail(), request.getPassword()),
            ipAddress, userAgent
        );
    }

    @Transactional
    public TokenResponse login(LoginRequest request, String ipAddress, String userAgent) {
        String identifier = request.getEmail() + ":" + ipAddress;

        if (redisTokenService.isUserLockedOut(identifier)) {
            auditService.logAuthEvent("auth.login.failed", "AUTH", null, "user", "LOGIN", "FAILURE", ipAddress, userAgent, "Account locked due to brute force");
            throw new LockedException("Account temporarily locked due to multiple failed attempts");
        }

        try {
            TokenResponse tokens = authenticateAndGenerateTokens(request, ipAddress, userAgent);
            redisTokenService.resetFailedLoginAttempts(identifier);
            return tokens;
        } catch (BadCredentialsException e) {
            redisTokenService.recordFailedLogin(identifier);
            int attempts = redisTokenService.getFailedLoginAttempts(identifier);
            
            if (attempts >= bruteForceMaxAttempts) {
                redisTokenService.lockoutUser(identifier, lockoutDurationMinutes);
                log.warn("Account locked for {} after {} failed attempts", request.getEmail(), attempts);
            }
            
            auditService.logAuthEvent("auth.login.failed", "AUTH", null, "user", "LOGIN", "FAILURE", ipAddress, userAgent, "Invalid credentials");
            throw e;
        }
    }

    @Transactional
    public TokenResponse refresh(RefreshTokenRequest request, String ipAddress, String userAgent) {
        String rawToken = request.getRefreshToken();
        
        if (!jwtTokenProvider.validateToken(rawToken)) {
            auditService.logAuthEvent("auth.token.refreshed", "AUTH", null, "token", "REFRESH", "FAILURE", ipAddress, userAgent, "Invalid refresh token");
            throw new BadCredentialsException("Invalid refresh token");
        }

        String jti = jwtTokenProvider.extractJti(rawToken);
        if (redisTokenService.isTokenBlacklisted(jti)) {
            auditService.logAuthEvent("auth.token.refreshed", "AUTH", null, "token", "REFRESH", "FAILURE", ipAddress, userAgent, "Token blacklisted");
            throw new BadCredentialsException("Refresh token has been revoked");
        }

        String tokenFamily = jwtTokenProvider.extractTokenFamily(rawToken);
        String tokenHash = hashToken(rawToken);

        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new BadCredentialsException("Refresh token not found"));

        if (!storedToken.isValid()) {
            revokeTokenFamily(tokenFamily);
            auditService.logAuthEvent("auth.token.refreshed", "AUTH", storedToken.getUser().getUuid(), "token", "REFRESH", "FAILURE", ipAddress, userAgent, "Token expired or revoked");
            throw new BadCredentialsException("Refresh token is expired or revoked");
        }

        String familyCurrentHash = redisTokenService.getRefreshTokenFamilyHash(tokenFamily);
        if (familyCurrentHash != null && !familyCurrentHash.equals(tokenHash)) {
            revokeTokenFamily(tokenFamily);
            redisTokenService.revokeRefreshTokenFamily(tokenFamily);
            auditService.logAuthEvent("auth.token.refreshed", "AUTH", storedToken.getUser().getUuid(), "token", "REFRESH", "FAILURE", ipAddress, userAgent, "Token reuse detected");
            throw new BadCredentialsException("Refresh token reuse detected. All tokens in this family have been revoked.");
        }

        User user = storedToken.getUser();
        if (!user.isActive()) {
            throw new AccessDeniedException("User account is deactivated");
        }

        Authentication authentication = new UsernamePasswordAuthenticationToken(
            new SecurityUser(user), null, new SecurityUser(user).getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        storedToken.setRevokedAt(LocalDateTime.now());
        refreshTokenRepository.save(storedToken);
        redisTokenService.blacklistToken(jti, jwtTokenProvider.extractExpiration(rawToken));

        String newAccessToken = jwtTokenProvider.generateAccessToken(authentication, user.getUuid());
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(authentication, tokenFamily);
        String newTokenHash = hashToken(newRefreshToken);

        RefreshToken newRefreshTokenEntity = RefreshToken.builder()
            .user(user)
            .tokenHash(newTokenHash)
            .tokenFamily(tokenFamily)
            .issuedAt(LocalDateTime.now())
            .expiresAt(LocalDateTime.now().plusDays(7))
            .ipAddress(parseIp(ipAddress))
            .userAgent(userAgent)
            .build();
        refreshTokenRepository.save(newRefreshTokenEntity);
        redisTokenService.storeRefreshTokenFamily(tokenFamily, newTokenHash);

        eventPublisher.publishTokenRefreshed(user);
        auditService.logAuthEvent("auth.token.refreshed", "AUTH", user.getUuid(), "token", "REFRESH", "SUCCESS", ipAddress, userAgent);

        return buildTokenResponse(newAccessToken, newRefreshToken);
    }

    @Transactional
    public void logout(String accessToken, String refreshToken, String ipAddress, String userAgent) {
        if (accessToken != null && jwtTokenProvider.validateToken(accessToken)) {
            String accessJti = jwtTokenProvider.extractJti(accessToken);
            redisTokenService.blacklistToken(accessJti, jwtTokenProvider.extractExpiration(accessToken));
        }

        if (refreshToken != null) {
            String refreshJti = jwtTokenProvider.extractJti(refreshToken);
            redisTokenService.blacklistToken(refreshJti, jwtTokenProvider.extractExpiration(refreshToken));
            
            String tokenHash = hashToken(refreshToken);
            refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(rt -> {
                rt.setRevokedAt(LocalDateTime.now());
                refreshTokenRepository.save(rt);
                
                UUID userUuid = rt.getUser().getUuid();
                auditService.logAuthEvent("auth.token.revoked", "AUTH", userUuid, "token", "LOGOUT", "SUCCESS", ipAddress, userAgent);
                eventPublisher.publishTokenRevoked(rt.getUser());
            });
        }
    }

    @Transactional(readOnly = true)
    public MeResponse getMe() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser securityUser)) {
            throw new BadCredentialsException("Not authenticated");
        }

        User user = userRepository.findByUuid(securityUser.getUuid())
            .orElseThrow(() -> new ResourceNotFoundException("User", "uuid", securityUser.getUuid()));

        return MeResponse.builder()
            .uuid(user.getUuid())
            .username(user.getUsername())
            .email(user.getEmail())
            .fullName(user.getFullName())
            .active(user.isActive())
            .verified(user.isVerified())
            .roles(user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
            .permissions(user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(p -> p.getName())
                .collect(Collectors.toSet()))
            .build();
    }

    private TokenResponse authenticateAndGenerateTokens(LoginRequest request, String ipAddress, String userAgent) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
        User user = userRepository.findByUuid(securityUser.getUuid())
            .orElseThrow(() -> new ResourceNotFoundException("User", "uuid", securityUser.getUuid()));

        if (user.isRequirePasswordChange()) {
            log.warn("User {} requires password change", user.getEmail());
        }

        String accessToken = jwtTokenProvider.generateAccessToken(authentication, user.getUuid());
        String tokenFamily = UUID.randomUUID().toString();
        String refreshToken = jwtTokenProvider.generateRefreshToken(authentication, tokenFamily);
        String tokenHash = hashToken(refreshToken);

        RefreshToken refreshTokenEntity = RefreshToken.builder()
            .user(user)
            .tokenHash(tokenHash)
            .tokenFamily(tokenFamily)
            .issuedAt(LocalDateTime.now())
            .expiresAt(LocalDateTime.now().plusDays(7))
            .ipAddress(parseIp(ipAddress))
            .userAgent(userAgent)
            .build();
        refreshTokenRepository.save(refreshTokenEntity);
        redisTokenService.storeRefreshTokenFamily(tokenFamily, tokenHash);

        eventPublisher.publishLoginSucceeded(user);
        auditService.logAuthEvent("auth.login.succeeded", "AUTH", user.getUuid(), "user", "LOGIN", "SUCCESS", ipAddress, userAgent);

        return buildTokenResponse(accessToken, refreshToken);
    }

    private void revokeTokenFamily(String tokenFamily) {
        refreshTokenRepository.findByTokenFamilyAndRevokedAtIsNull(tokenFamily)
            .forEach(rt -> {
                rt.setRevokedAt(LocalDateTime.now());
                refreshTokenRepository.save(rt);
            });
    }

    private TokenResponse buildTokenResponse(String accessToken, String refreshToken) {
        Instant now = Instant.now();
        return TokenResponse.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .tokenType("Bearer")
            .expiresIn(accessTokenExpirationMs / 1000)
            .issuedAt(now)
            .expiresAt(now.plusMillis(accessTokenExpirationMs))
            .build();
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(token.getBytes()));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Failed to hash token", e);
        }
    }

    private InetAddress parseIp(String ipAddress) {
        try {
            return ipAddress != null ? InetAddress.getByName(ipAddress) : null;
        } catch (Exception e) {
            return null;
        }
    }
}
