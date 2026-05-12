package br.com.api.socialgoose.modules.auth.infrastructure;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    @Value("${app.security.jwt.secret}")
    private String jwtSecret;

    @Value("${app.security.jwt.access-token-expiration:900000}")
    private long accessTokenExpirationMs;

    @Value("${app.security.jwt.refresh-token-expiration:604800000}")
    private long refreshTokenExpirationMs;

    @Value("${app.security.jwt.issuer:socialgoose}")
    private String issuer;

    private SecretKey getSigningKey() {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(jwtSecret);
        } catch (DecodingException ex) {
            keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(Authentication authentication, UUID userUuid) {
        Instant now = Instant.now();
        Instant expiry = now.plus(accessTokenExpirationMs, ChronoUnit.MILLIS);
        
        Set<String> roles = authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .filter(auth -> auth.startsWith("ROLE_"))
            .map(auth -> auth.replace("ROLE_", ""))
            .collect(Collectors.toSet());
        
        Set<String> permissions = authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .filter(auth -> !auth.startsWith("ROLE_"))
            .collect(Collectors.toSet());

        String jti = UUID.randomUUID().toString();

        return Jwts.builder()
            .subject(authentication.getName())
            .id(jti)
            .issuer(issuer)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .claim("uuid", userUuid.toString())
            .claim("roles", roles)
            .claim("permissions", permissions)
            .claim("type", "access")
            .signWith(getSigningKey(), Jwts.SIG.HS512)
            .compact();
    }

    public String generateRefreshToken(Authentication authentication, String tokenFamily) {
        Instant now = Instant.now();
        Instant expiry = now.plus(refreshTokenExpirationMs, ChronoUnit.MILLIS);
        String jti = UUID.randomUUID().toString();

        return Jwts.builder()
            .subject(authentication.getName())
            .id(jti)
            .issuer(issuer)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .claim("tokenFamily", tokenFamily)
            .claim("type", "refresh")
            .signWith(getSigningKey(), Jwts.SIG.HS512)
            .compact();
    }

    public String extractJti(String token) {
        return parseToken(token).getPayload().getId();
    }

    public String extractSubject(String token) {
        return parseToken(token).getPayload().getSubject();
    }

    public UUID extractUserUuid(String token) {
        Claims claims = parseToken(token).getPayload();
        return UUID.fromString(claims.get("uuid", String.class));
    }

    public String extractTokenFamily(String token) {
        Claims claims = parseToken(token).getPayload();
        return claims.get("tokenFamily", String.class);
    }

    public String extractTokenType(String token) {
        Claims claims = parseToken(token).getPayload();
        return claims.get("type", String.class);
    }

    public Instant extractExpiration(String token) {
        return parseToken(token).getPayload().getExpiration().toInstant();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return !isTokenExpired(token);
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean isTokenExpired(String token) {
        return parseToken(token).getPayload().getExpiration().before(Date.from(Instant.now()));
    }

    private Jws<Claims> parseToken(String token) {
        return Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token);
    }
}
