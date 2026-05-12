---
trigger: model_decision
description: Regras para Spring Modulith: arquitetura modular, eventos, dependências entre módulos e ApplicationModulith.
globs:
---

# Regras de Desenvolvimento - Spring Modulith

## Visão Geral

Spring Modulith é uma framework para implementar arquitetura modular em aplicações Spring Boot. Ele fornece:
- **Estrutura modular**: Organização lógica do código em módulos funcionais
- **Eventos**: Comunicação assíncrona entre módulos via ApplicationEvent
- **Dependências**: Verificação automática de dependências entre módulos
- **Observabilidade**: Visualização da arquitetura e dependências

## Estrutura de Módulos

### Definição de Módulos

Um módulo Spring Modulith é um pacote Java que contém classes relacionadas a um domínio específico.

```java
// br.com.api.socialgoose.modules/user/UserModule.java
package br.com.api.socialgoose.modules.user;

import org.springframework.modulith.ApplicationModule;

@ApplicationModule
public class UserModule {
    // Configurações específicas do módulo
}
```

### Tipos de Módulos

- **Módulo Principal**: Contém a classe principal da aplicação
- **Módulo de Domínio**: Contém lógica de negócio específica
- **Módulo de Infraestrutura**: Contém configurações compartilhadas

## Eventos entre Módulos

### Publicação de Eventos

Use `ApplicationEventPublisher` para publicar eventos que outros módulos podem consumir.

```java
@Service
public class UserService {

    private final ApplicationEventPublisher eventPublisher;

    public UserService(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void createUser(User user) {
        userRepository.save(user);
        
        // Publica evento para outros módulos
        eventPublisher.publishEvent(new UserCreatedEvent(user.getId(), user.getEmail()));
    }
}
```

### Definição de Eventos

```java
package br.com.api.socialgoose.modules.user.events;

import org.jmolecules.event.annotation.DomainEvent;

@DomainEvent
public record UserCreatedEvent(Long userId, String email) {}
```

### Consumo de Eventos

Use `@EventListener` para consumir eventos de outros módulos.

```java
@Service
public class NotificationService {

    @EventListener
    public void handleUserCreated(UserCreatedEvent event) {
        // Envia notificação de boas-vindas
        sendWelcomeEmail(event.email());
    }
}
```

## Dependências entre Módulos

### Regras de Dependência

- **Módulos não devem ter dependências circulares**
- **Dependências devem ser explícitas e justificadas**
- **Use interfaces para reduzir acoplamento**

### Anotação de Dependências

```java
@ApplicationModule(
    dependsOn = { "user", "post" }
)
public class NotificationModule {
    // Este módulo depende dos módulos user e post
}
```

### Verificação de Dependências

Spring Modulith verifica automaticamente dependências na inicialização.

```bash
./gradlew checkModulith
```

## Testes de Módulos

### Testes de Integração de Módulos

```java
@ModulithTest
class UserModuleTests {

    @ApplicationModuleTest(UserModule.class)
    void verifiesUserModuleStructure(ApplicationModule module) {
        // Verifica estrutura do módulo
    }

    @ApplicationModuleTest
    void createsUser(UserRepository repository) {
        // Testa funcionalidade do módulo
    }
}
```

### Testes de Eventos

```java
@ModulithTest
class EventTests {

    @Test
    void userCreatedEventIsPublished(ApplicationEventPublisher publisher) {
        // Testa publicação de eventos
    }
}
```

## Observabilidade

### Visualização da Arquitetura

Spring Modulith fornece visualização automática da arquitetura via Actuator.

```properties
# application.properties
spring.application.name=socialgoose
management.endpoints.web.exposure.include=modulith
```

Acesse: `http://localhost:8080/actuator/modulith`

### Documentação de Módulos

```java
@ApplicationModule(
    type = Type.OPEN,
    displayName = "User Module",
    description = "Gerencia usuários e autenticação"
)
public class UserModule {
    // ...
}
```

## Boas Práticas

### Coesão de Módulos

- **Um módulo deve ter uma responsabilidade única**
- **Classes relacionadas devem estar no mesmo módulo**
- **Evite módulos muito grandes**

### Acoplamento

- **Minimize dependências entre módulos**
- **Use eventos para comunicação assíncrona**
- **Prefira interfaces sobre implementações**

### Nomenclatura

- **Nome de módulos em lowercase**: `user`, `post`, `notification`
- **Eventos com sufixo `Event`**: `UserCreatedEvent`, `PostPublishedEvent`
- **Pacotes seguem estrutura do módulo**: `br.com.api.socialgoose.modules.user`

## Configuração

### Dependências Gradle

```gradle
dependencies {
    implementation 'org.springframework.modulith:spring-modulith-starter-core'
    implementation 'org.springframework.modulith:spring-modulith-starter-jpa'
    implementation 'org.springframework.modulith:spring-modulith-events-api'
    implementation 'org.springframework.modulith:spring-modulith-events-amqp'
    testImplementation 'org.springframework.modulith:spring-modulith-starter-test'
}
```

### Configuração application.properties

```properties
# Spring Modulith
spring.modulith.events.external-processing.enabled=true
spring.modulith.observability.enable-restart=true
```

## Skills Recomendadas

Quando esta regra for ativada, as seguintes skills são as mais adequadas para auxiliar no desenvolvimento:

- **ddd-strategic-design**: Para design de domínios e bounded contexts
- **ddd-tactical-patterns**: Para padrões táticos de DDD (aggregates, events, repositories)
- **event-sourcing-architect**: Para arquitetura baseada em eventos

## Módulos Relacionados

Para regras relacionadas, consulte:

- **backend-core.md**: Princípios fundamentais e estrutura de pastas
- **backend-graphql.md**: GraphQL com Netflix DGS
- **backend-api.md**: API REST e controllers
- **backend-data.md**: Spring Data JPA e repositories
- **backend-testing.md**: Testes de integração com Testcontainers
