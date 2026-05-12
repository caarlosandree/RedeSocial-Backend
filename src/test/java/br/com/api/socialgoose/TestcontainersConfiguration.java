package br.com.api.socialgoose;

import br.com.api.socialgoose.modules.auth.infrastructure.RedisTokenService;
import br.com.api.socialgoose.modules.messaging.application.AuthEventPublisher;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

    @Bean
    @Primary
    AuthEventPublisher testAuthEventPublisher() {
        return new AuthEventPublisher(event -> {
        });
    }

    @Bean
    @Primary
    RedisTokenService testRedisTokenService() {
        return new InMemoryRedisTokenService();
    }

    private static final class InMemoryRedisTokenService extends RedisTokenService {

        private final Map<String, String> values = new ConcurrentHashMap<>();

        private InMemoryRedisTokenService() {
            super(null);
        }

        @Override
        public void blacklistToken(String jti, Instant expiresAt) {
            values.put("token:blacklist:" + jti, "revoked");
        }

        @Override
        public boolean isTokenBlacklisted(String jti) {
            return values.containsKey("token:blacklist:" + jti);
        }

        @Override
        public void storeRefreshTokenFamily(String tokenFamily, String currentTokenHash) {
            values.put("refresh:family:" + tokenFamily, currentTokenHash);
        }

        @Override
        public String getRefreshTokenFamilyHash(String tokenFamily) {
            return values.get("refresh:family:" + tokenFamily);
        }

        @Override
        public void revokeRefreshTokenFamily(String tokenFamily) {
            values.remove("refresh:family:" + tokenFamily);
        }

        @Override
        public boolean isRateLimited(String keyPrefix, String identifier, int maxRequests, int windowSeconds) {
            String key = "rate:limit:" + keyPrefix + ":" + identifier;
            int count = Integer.parseInt(values.getOrDefault(key, "0"));
            if (count >= maxRequests) {
                return true;
            }
            values.put(key, Integer.toString(count + 1));
            return false;
        }

        @Override
        public void recordFailedLogin(String identifier) {
            String key = "login:attempts:" + identifier;
            int count = Integer.parseInt(values.getOrDefault(key, "0"));
            values.put(key, Integer.toString(count + 1));
        }

        @Override
        public int getFailedLoginAttempts(String identifier) {
            return Integer.parseInt(values.getOrDefault("login:attempts:" + identifier, "0"));
        }

        @Override
        public void resetFailedLoginAttempts(String identifier) {
            values.remove("login:attempts:" + identifier);
        }

        @Override
        public void lockoutUser(String identifier, int durationMinutes) {
            values.put("brute:force:" + identifier, "locked");
        }

        @Override
        public boolean isUserLockedOut(String identifier) {
            return values.containsKey("brute:force:" + identifier);
        }

        @Override
        public void revokeAllUserTokens(Long userId, Instant expiresAt) {
            values.put("user:tokens:" + userId, "revoked-all:" + UUID.randomUUID());
        }

        @Override
        public boolean areAllUserTokensRevoked(Long userId) {
            return values.containsKey("user:tokens:" + userId);
        }
    }
}
