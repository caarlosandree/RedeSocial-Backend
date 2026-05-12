package br.com.api.socialgoose.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.transaction.RabbitTransactionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class RabbitMQConfig {

    public static final String AUTH_EXCHANGE = "auth.exchange";
    public static final String DLX_EXCHANGE = "auth.dlx";
    public static final String DLQ_SUFFIX = ".dlq";

    @Bean
    public DirectExchange authExchange() {
        return new DirectExchange(AUTH_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DLX_EXCHANGE, true, false);
    }

    @Bean
    public Queue userRegisteredQueue() {
        return QueueBuilder.durable("auth.user.registered.queue")
            .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
            .withArgument("x-dead-letter-routing-key", "auth.user.registered" + DLQ_SUFFIX)
            .build();
    }

    @Bean
    public Queue loginSucceededQueue() {
        return QueueBuilder.durable("auth.login.succeeded.queue")
            .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
            .withArgument("x-dead-letter-routing-key", "auth.login.succeeded" + DLQ_SUFFIX)
            .build();
    }

    @Bean
    public Queue loginFailedQueue() {
        return QueueBuilder.durable("auth.login.failed.queue")
            .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
            .withArgument("x-dead-letter-routing-key", "auth.login.failed" + DLQ_SUFFIX)
            .build();
    }

    @Bean
    public Queue tokenRefreshedQueue() {
        return QueueBuilder.durable("auth.token.refreshed.queue")
            .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
            .withArgument("x-dead-letter-routing-key", "auth.token.refreshed" + DLQ_SUFFIX)
            .build();
    }

    @Bean
    public Queue tokenRevokedQueue() {
        return QueueBuilder.durable("auth.token.revoked.queue")
            .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
            .withArgument("x-dead-letter-routing-key", "auth.token.revoked" + DLQ_SUFFIX)
            .build();
    }

    @Bean
    public Queue userRegisteredDlq() {
        return QueueBuilder.durable("auth.user.registered" + DLQ_SUFFIX).build();
    }

    @Bean
    public Queue loginSucceededDlq() {
        return QueueBuilder.durable("auth.login.succeeded" + DLQ_SUFFIX).build();
    }

    @Bean
    public Queue loginFailedDlq() {
        return QueueBuilder.durable("auth.login.failed" + DLQ_SUFFIX).build();
    }

    @Bean
    public Queue tokenRefreshedDlq() {
        return QueueBuilder.durable("auth.token.refreshed" + DLQ_SUFFIX).build();
    }

    @Bean
    public Queue tokenRevokedDlq() {
        return QueueBuilder.durable("auth.token.revoked" + DLQ_SUFFIX).build();
    }

    @Bean
    public Binding userRegisteredBinding() {
        return BindingBuilder.bind(userRegisteredQueue()).to(authExchange()).with("auth.user.registered");
    }

    @Bean
    public Binding loginSucceededBinding() {
        return BindingBuilder.bind(loginSucceededQueue()).to(authExchange()).with("auth.login.succeeded");
    }

    @Bean
    public Binding loginFailedBinding() {
        return BindingBuilder.bind(loginFailedQueue()).to(authExchange()).with("auth.login.failed");
    }

    @Bean
    public Binding tokenRefreshedBinding() {
        return BindingBuilder.bind(tokenRefreshedQueue()).to(authExchange()).with("auth.token.refreshed");
    }

    @Bean
    public Binding tokenRevokedBinding() {
        return BindingBuilder.bind(tokenRevokedQueue()).to(authExchange()).with("auth.token.revoked");
    }

    @Bean
    public Binding userRegisteredDlqBinding() {
        return BindingBuilder.bind(userRegisteredDlq()).to(deadLetterExchange()).with("auth.user.registered" + DLQ_SUFFIX);
    }

    @Bean
    public Binding loginSucceededDlqBinding() {
        return BindingBuilder.bind(loginSucceededDlq()).to(deadLetterExchange()).with("auth.login.succeeded" + DLQ_SUFFIX);
    }

    @Bean
    public Binding loginFailedDlqBinding() {
        return BindingBuilder.bind(loginFailedDlq()).to(deadLetterExchange()).with("auth.login.failed" + DLQ_SUFFIX);
    }

    @Bean
    public Binding tokenRefreshedDlqBinding() {
        return BindingBuilder.bind(tokenRefreshedDlq()).to(deadLetterExchange()).with("auth.token.refreshed" + DLQ_SUFFIX);
    }

    @Bean
    public Binding tokenRevokedDlqBinding() {
        return BindingBuilder.bind(tokenRevokedDlq()).to(deadLetterExchange()).with("auth.token.revoked" + DLQ_SUFFIX);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setChannelTransacted(true);
        return template;
    }

    @Bean
    public PlatformTransactionManager rabbitTransactionManager(ConnectionFactory connectionFactory) {
        return new RabbitTransactionManager(connectionFactory);
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setDefaultRequeueRejected(false);
        factory.setChannelTransacted(true);
        return factory;
    }
}
