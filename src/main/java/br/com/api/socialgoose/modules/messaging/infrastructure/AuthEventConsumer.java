package br.com.api.socialgoose.modules.messaging.infrastructure;

import br.com.api.socialgoose.modules.messaging.domain.AuthEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEventConsumer {

    @RabbitListener(queues = "auth.user.registered.queue", containerFactory = "rabbitListenerContainerFactory")
    public void handleUserRegistered(AuthEvent event) {
        log.info("[RabbitMQ] User registered: {} ({}) at {}", event.userId(), event.email(), event.timestamp());
    }

    @RabbitListener(queues = "auth.login.succeeded.queue", containerFactory = "rabbitListenerContainerFactory")
    public void handleLoginSucceeded(AuthEvent event) {
        log.info("[RabbitMQ] Login succeeded: {} at {}", event.userId(), event.timestamp());
    }

    @RabbitListener(queues = "auth.login.failed.queue", containerFactory = "rabbitListenerContainerFactory")
    public void handleLoginFailed(AuthEvent event) {
        log.warn("[RabbitMQ] Login failed: {} at {}. Reason: {}", event.email(), event.timestamp(), event.details());
    }

    @RabbitListener(queues = "auth.token.refreshed.queue", containerFactory = "rabbitListenerContainerFactory")
    public void handleTokenRefreshed(AuthEvent event) {
        log.info("[RabbitMQ] Token refreshed: {} at {}", event.userId(), event.timestamp());
    }

    @RabbitListener(queues = "auth.token.revoked.queue", containerFactory = "rabbitListenerContainerFactory")
    public void handleTokenRevoked(AuthEvent event) {
        log.info("[RabbitMQ] Token revoked: {} at {}", event.userId(), event.timestamp());
    }
}
