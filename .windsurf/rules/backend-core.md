---
trigger: always_on
description: Regras fundamentais de desenvolvimento backend: princípios, estrutura, nomenclatura, formatação e padrões básicos do Java e Spring Boot.
globs: 
---

# Regras de Desenvolvimento - Backend Core

## Stack Tecnológica

- **Java 25**, **Spring Boot 4.0.6**, **Spring Modulith 2.0.6**
- **GraphQL (Netflix DGS 8.3.0)**, **Spring Web**, **Spring Data JPA**
- **Spring Security + OAuth2** (Authorization Server, Client, Resource Server)
- **WebSocket**, **RabbitMQ/AMQP**, **Redis**, **Quartz**
- **Gradle**, **PostgreSQL**, **H2**, **Flyway**
- **Bean Validation**, **Lombok**, **SpringDoc OpenAPI**, **Testcontainers**
- **Micrometer Tracing & OpenTelemetry**

## Princípios Gerais

- **Código limpo**: clareza > concisão, nomes descritivos, princípios SOLID
- **Consistência**: estilo uniforme, convenções Java, padrões do projeto
- **Manutenibilidade**: métodos pequenos (~50 linhas), responsabilidade única, documentar decisões complexas

## Organização e Estrutura

### Estrutura de Pastas (Spring Modulith)

```
backend/
  ├── src/main/java/br/com/api/socialgoose/
  │   ├── SocialGooseApplication.java
  │   ├── config/                     # Configurações globais
  │   ├── shared/                     # Utilitários compartilhados
  │   └── modules/                    # Módulos Spring Modulith
  │       ├── user/                   # Controller, Service, Repository, Entity, DTO, events
  │       ├── post/
  │       └── notification/
  ├── src/main/resources/
  │   ├── application.properties
  │   ├── graphql/                   # Schemas GraphQL
  │   └── db/migration/              # Scripts Flyway
  ├── build.gradle
  └── .env.example
```

### Nomenclatura

- **Pacotes**: `lowercase` com pontos (`br.com.api.socialgoose.controller`)
- **Classes**: `PascalCase` (`UserController.java`, `UserService.java`)
- **Testes**: sufixo `Test` (`UserControllerTest.java`)
- **Variáveis/Métodos**: `camelCase` (`userName`, `getUserData()`)
- **Constantes**: `UPPER_SNAKE_CASE` (`MAX_RETRY_ATTEMPTS`)
- **Nomes descritivos**: ✅ `getUserById()` ❌ `get()`

### Formatação

- **Indentação**: 4 espaços
- **Linhas**: máximo 120 caracteres
- **Ferramentas**: `google-java-format`, `checkstyle`, `spotbugs`
- **Comentários**: explique o **porquê**, não o **o quê**. Use JavaDoc em métodos públicos.

## Padrões Específicos

### Java
- Convenções Java, interfaces para desacoplamento, composição > herança
- `Optional` para valores nulos, enums para constantes

### Spring Boot
- Dependency injection por construtor (não `@Autowired` em campos)
- `@Configuration` para configurações, profiles por ambiente
- Retorne DTOs, não entidades JPA

### Gradle
- Organize dependências por escopo, use version catalogs
- Plugins do Spring Boot

### Configuração
- `application.properties`/`.yml` com profiles
- Valide variáveis obrigatórias na inicialização
- `@ConfigurationProperties` para configs tipadas

## Git e Commits

- Commits atômicos e frequentes
- Padrão: `tipo: descrição curta` (ex: `feat: adiciona endpoint`)
- Consulte `commit.mdc` para padrões detalhados

## Documentação

- README atualizado com setup e decisões arquiteturais
- Swagger/OpenAPI para endpoints REST
- Documente versionamento e breaking changes

## Docs Oficiais

- [Spring Boot 4.0.6](https://docs.spring.io/spring-boot/documentation.html)
- [Spring Modulith 2.0.6](https://docs.spring.io/spring-modulith/reference/)
- [Netflix DGS](https://netflix.github.io/dgs/)
- [Spring Security OAuth2](https://docs.spring.io/spring-security/reference/servlet/oauth2/index.html)

## Skills Recomendadas

- **java-pro**: Java 25 moderno, patterns, Optional
- **spring-boot**: Auto-configuração, profiles, DI
- **backend-dev-guidelines**: Arquitetura, estrutura, boas práticas

## Módulos Relacionados

- **backend-modulith.md**: Spring Modulith, eventos, dependências
- **backend-graphql.md**: Netflix DGS, schemas, resolvers
- **backend-oauth2.md**: OAuth2 Authorization/Resource Server
- **backend-websocket.md**: WebSocket, STOMP, tempo real
- **backend-api.md**: REST, controllers, DTOs, validação
- **backend-data.md**: Spring Data JPA, repositories, migrations
- **backend-performance.md**: Caching, Redis, otimizações
- **backend-concurrency.md**: Virtual Threads, @Async, thread safety
- **backend-security.md**: Validação, SQL injection, CORS
- **backend-testing.md**: Testes unitários, Testcontainers
- **backend-observability.md**: Logging, Micrometer Tracing