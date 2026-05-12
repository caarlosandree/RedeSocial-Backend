package br.com.api.socialgoose.modules.messaging.domain;

import java.time.Instant;
import java.util.UUID;
import org.springframework.modulith.events.Externalized;

@Externalized("auth.exchange::auth.#{eventType}")
public record AuthEvent(
    UUID eventId,
    String eventType,
    UUID userId,
    String email,
    String ipAddress,
    String userAgent,
    Instant timestamp,
    String details
) {
    public AuthEvent(String eventType, UUID userId, String email, String ipAddress, String userAgent, String details) {
        this(UUID.randomUUID(), eventType, userId, email, ipAddress, userAgent, Instant.now(), details);
    }
}
