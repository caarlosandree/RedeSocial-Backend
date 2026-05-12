# Agent Instructions (SocialGoose Backend)

## Estrutura do projeto
- `backend/`: Spring Boot 4.0.6 (Java 25 + Gradle)
  - Spring Modulith 2.0.6 para arquitetura modular
  - GraphQL com Netflix DGS 8.3.0
  - OAuth2 Authorization Server/Client/Resource Server
  - WebSocket para comunicação em tempo real
  - RabbitMQ/AMQP para mensageria
  - Redis para cache
  - Quartz para agendamento
  - PostgreSQL + Flyway para migrations
  - Testcontainers para testes de integração

## Regras do projeto (leia e siga; não duplique no código)
- Backend: `.windsurf/rules/backend-core.md`, `.windsurf/rules/backend-*.md`
- Commits: `.windsurf/rules/commit.md`

## Comandos canônicos (execute na pasta do app)
- Backend: `./gradlew test`, `./gradlew build`, `./gradlew checkModulith`

## Restrições importantes
- Não crie arquivos `.md` sem solicitação explícita do usuário.
- Não faça `git commit`/`git push` sem o usuário pedir.
- Não rode servidores de desenvolvimento (assuma que já estão online).

## Convenções do backend
- **Spring Modulith**: Organize código em módulos funcionais; use eventos para comunicação entre módulos.
- **GraphQL**: Use Netflix DGS para resolvers; mantenha schemas versionados.
- **OAuth2**: Use Authorization Server para autenticação; proteja endpoints com JWT.
- **Controllers REST**: Retornem DTOs (não Entity); validação com Jakarta; versionamento via `/api/v1/`.
- **WebSocket**: Use STOMP para mensageria; autenticação via JWT token.
- **Migrations**: Use Flyway para todas as mudanças de schema.
- **Testes**: Use Testcontainers para testes de integração com infraestrutura real.
