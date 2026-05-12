package br.com.api.socialgoose.modules.messaging.application;

import br.com.api.socialgoose.modules.messaging.domain.AuthEvent;
import br.com.api.socialgoose.modules.user.domain.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    public void publishUserRegistered(User user) {
        AuthEvent event = new AuthEvent("auth.user.registered", user.getUuid(), user.getEmail(), null, null, null);
        eventPublisher.publishEvent(event);
        log.debug("Published auth.user.registered event for user: {}", user.getUuid());
    }

    public void publishLoginSucceeded(User user) {
        AuthEvent event = new AuthEvent("auth.login.succeeded", user.getUuid(), user.getEmail(), null, null, null);
        eventPublisher.publishEvent(event);
        log.debug("Published auth.login.succeeded event for user: {}", user.getUuid());
    }

    public void publishLoginFailed(String email, String reason) {
        AuthEvent event = new AuthEvent("auth.login.failed", null, email, null, null, reason);
        eventPublisher.publishEvent(event);
        log.debug("Published auth.login.failed event for email: {}", email);
    }

    public void publishTokenRefreshed(User user) {
        AuthEvent event = new AuthEvent("auth.token.refreshed", user.getUuid(), user.getEmail(), null, null, null);
        eventPublisher.publishEvent(event);
        log.debug("Published auth.token.refreshed event for user: {}", user.getUuid());
    }

    public void publishTokenRevoked(User user) {
        AuthEvent event = new AuthEvent("auth.token.revoked", user.getUuid(), user.getEmail(), null, null, null);
        eventPublisher.publishEvent(event);
        log.debug("Published auth.token.revoked event for user: {}", user.getUuid());
    }
}
