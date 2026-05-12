package br.com.api.socialgoose.modules.auth.infrastructure;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RedisTokenService {

    private static final String TOKEN_BLACKLIST_PREFIX = "token:blacklist:";
    private static final String REFRESH_TOKEN_FAMILY_PREFIX = "refresh:family:";
    private static final String RATE_LIMIT_PREFIX = "rate:limit:";
    private static final String BRUTE_FORCE_PREFIX = "brute:force:";
    private static final String LOGIN_ATTEMPTS_PREFIX = "login:attempts:";

    private final RedisTemplate<String, String> redisTemplate;

    public void blacklistToken(String jti, Instant expiresAt) {
        String key = TOKEN_BLACKLIST_PREFIX + jti;
        long ttl = Duration.between(Instant.now(), expiresAt).getSeconds();
        if (ttl > 0) {
            redisTemplate.opsForValue().set(key, "revoked", ttl, TimeUnit.SECONDS);
        }
    }

    public boolean isTokenBlacklisted(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(TOKEN_BLACKLIST_PREFIX + jti));
    }

    public void storeRefreshTokenFamily(String tokenFamily, String currentTokenHash) {
        String key = REFRESH_TOKEN_FAMILY_PREFIX + tokenFamily;
        redisTemplate.opsForValue().set(key, currentTokenHash, 7, TimeUnit.DAYS);
    }

    public String getRefreshTokenFamilyHash(String tokenFamily) {
        return redisTemplate.opsForValue().get(REFRESH_TOKEN_FAMILY_PREFIX + tokenFamily);
    }

    public void revokeRefreshTokenFamily(String tokenFamily) {
        String key = REFRESH_TOKEN_FAMILY_PREFIX + tokenFamily;
        redisTemplate.delete(key);
    }

    public boolean isRateLimited(String keyPrefix, String identifier, int maxRequests, int windowSeconds) {
        String key = RATE_LIMIT_PREFIX + keyPrefix + ":" + identifier;
        String current = redisTemplate.opsForValue().get(key);
        
        if (current == null) {
            redisTemplate.opsForValue().set(key, "1", windowSeconds, TimeUnit.SECONDS);
            return false;
        }
        
        int count = Integer.parseInt(current);
        if (count >= maxRequests) {
            return true;
        }
        
        redisTemplate.opsForValue().increment(key);
        return false;
    }

    public void recordFailedLogin(String identifier) {
        String key = LOGIN_ATTEMPTS_PREFIX + identifier;
        redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, 30, TimeUnit.MINUTES);
    }

    public int getFailedLoginAttempts(String identifier) {
        String key = LOGIN_ATTEMPTS_PREFIX + identifier;
        String value = redisTemplate.opsForValue().get(key);
        return value != null ? Integer.parseInt(value) : 0;
    }

    public void resetFailedLoginAttempts(String identifier) {
        String key = LOGIN_ATTEMPTS_PREFIX + identifier;
        redisTemplate.delete(key);
    }

    public void lockoutUser(String identifier, int durationMinutes) {
        String key = BRUTE_FORCE_PREFIX + identifier;
        redisTemplate.opsForValue().set(key, "locked", durationMinutes, TimeUnit.MINUTES);
    }

    public boolean isUserLockedOut(String identifier) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BRUTE_FORCE_PREFIX + identifier));
    }

    public void revokeAllUserTokens(Long userId, Instant expiresAt) {
        String key = "user:tokens:" + userId;
        redisTemplate.opsForSet().add(key, "revoked-all:" + UUID.randomUUID());
        long ttl = Duration.between(Instant.now(), expiresAt).getSeconds();
        if (ttl > 0) {
            redisTemplate.expire(key, ttl, TimeUnit.SECONDS);
        }
    }

    public boolean areAllUserTokensRevoked(Long userId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey("user:tokens:" + userId));
    }
}
