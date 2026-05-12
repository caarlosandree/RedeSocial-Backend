---
trigger: model_decision
description: Regras para PostgreSQL: schema design, indexing, query optimization, connection pool, security, RLS e Flyway migrations seguindo melhores práticas do postgres-best-practices.
globs: ["**/*.sql", "**/application.properties", "**/application-*.properties", "**/Entity.java", "**/Repository.java"]
---

# Regras de Desenvolvimento - PostgreSQL

## Visão Geral

Este projeto usa **PostgreSQL** como banco de dados principal, com **Flyway** para migrations e **HikariCP** como connection pool. As regras seguem as melhores práticas do skill postgres-best-practices da Supabase.

## Configuração

### application.properties

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/socialgoose-dev
spring.datasource.username=postgres
spring.datasource.password=${DB_PASSWORD:postgres}

# CONNECTION POOL (HIKARICP) - CRITICAL
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.max-lifetime=1800000
spring.datasource.hikari.connection-test-query=SELECT 1

# JPA/HIBERNATE
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.jdbc.batch_size=50
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.jdbc.fetch_size=100
spring.jpa.open-in-view=false

# FLYWAY
spring.flyway.enabled=true
spring.flyway.baseline-on-migrate=true
spring.flyway.locations=classpath:db/migration
spring.flyway.validate-on-migrate=true
spring.flyway.clean-disabled=true
```

### application-prod.properties

```properties
spring.datasource.hikari.maximum-pool-size=50
spring.datasource.hikari.minimum-idle=10
spring.datasource.hikari.connection-init-sql=SET TIME ZONE 'UTC'; SET sslmode=require
spring.jpa.properties.hibernate.jdbc.batch_size=100
spring.jpa.properties.hibernate.jdbc.fetch_size=200
```

## Schema Design (schema-* rules)

### Tipos de Dados

- **PRIMARY KEY**: Use `BIGSERIAL GENERATED ALWAYS AS IDENTITY` para tabelas de referência
- **UUID**: Use apenas quando precisar de global uniqueness/opacity
- **Normalização**: Normalize primeiro (3NF), denormalize apenas quando comprovado necessário
- **NOT NULL**: Use em todo lugar onde for semanticamente necessário
- **TIMESTAMPTZ**: Para event time (preferido sobre TIMESTAMP)
- **NUMERIC**: Para dinheiro (preferido sobre DECIMAL/DOUBLE)
- **TEXT**: Para strings (preferido sobre VARCHAR com length arbitrário)
- **BIGINT**: Para inteiros, DOUBLE PRECISION para floats

### Identificadores

```sql
-- CORRETO: snake_case, sem aspas
CREATE TABLE users (id BIGSERIAL PRIMARY KEY, user_name VARCHAR(255));

-- INCORRETO: camelCase ou com aspas
CREATE TABLE Users ("Id" BIGSERIAL PRIMARY KEY);
```

### Foreign Keys

**CRITICAL**: PostgreSQL NÃO indexa automaticamente colunas FK. Indexe manualmente:

```sql
CREATE TABLE posts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE
);

-- ÍNDICE FK MANUAL (OBRIGATÓRIO)
CREATE INDEX idx_posts_user_id ON posts(user_id);
```

## Indexing (query-missing-indexes, schema-partial-indexes)

### Regras de Indexing

- **Indexe FKs manualmente** (CRITICAL)
- **Indexe colunas frequentemente filtradas/ordenadas**
- **Use índices parciais** para dados filtrados frequentemente
- **Evite índices em colunas com baixa cardinalidade**
- **Use EXPLAIN ANALYZE** para validar uso de índices

### Exemplos

```sql
-- FK indexes (OBRIGATÓRIO)
CREATE INDEX idx_posts_user_id ON posts(user_id);
CREATE INDEX idx_comments_post_id ON comments(post_id);

-- Colunas filtradas
CREATE INDEX idx_users_email ON users(email);

-- Índices compostos
CREATE INDEX idx_posts_user_created ON posts(user_id, created_at DESC);

-- Índices parciais (HIGH priority)
CREATE INDEX idx_posts_published ON posts(created_at DESC) WHERE is_published = true;
```

## Query Optimization (query-* rules)

### Regras

- Use **EXPLAIN ANALYZE** para analisar plano de execução
- Evite **N+1 queries** com JOIN FETCH ou @EntityGraph
- Use **batch operations** para inserts em massa
- Use **pagination** para grandes datasets
- Para offset grande, use **keyset pagination**

### Exemplos

```java
// Evite N+1
@Query("SELECT u FROM User u LEFT JOIN FETCH u.posts WHERE u.id = :id")
User findByIdWithPosts(@Param("id") Long id);

// Batch inserts
@Transactional
public void batchInsert(List<User> users) {
    for (int i = 0; i < users.size(); i++) {
        userRepository.save(users.get(i));
        if (i % 50 == 0) {
            entityManager.flush();
            entityManager.clear();
        }
    }
}

// Pagination
Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
Page<Post> posts = postRepository.findAll(pageable);
```

## Connection Pool (conn-* rules)

### Fórmula

```
maximum_pool_size = (core_count * 2) + effective_spindle_count
```

### Configuração por Ambiente

| Ambiente | Maximum Pool | Minimum Idle | Timeout |
|----------|--------------|--------------|---------|
| Dev      | 20           | 5            | 30s     |
| Prod     | 50           | 10           | 20s     |

## Security & RLS (security-* rules)

### SQL Injection Prevention

```java
// Use parâmetros (JPA faz isso automaticamente)
@Query("SELECT u FROM User u WHERE u.email = :email")
User findByEmail(@Param("email") String email);

// NUNCA concatene strings
```

### Row-Level Security

```sql
ALTER TABLE posts ENABLE ROW LEVEL SECURITY;

CREATE POLICY user_posts_policy ON posts
    FOR SELECT
    USING (user_id = current_setting('app.current_user_id')::BIGINT);
```

### SSL

```properties
# Production: SSL obrigatório
spring.datasource.hikari.connection-init-sql=SET sslmode=require
```

## Flyway Migrations

### Estrutura

```
src/main/resources/db/migration/
  ├── V1__Initial_Setup.sql
  ├── V2__Add_User_Avatar.sql
  └── V3__Create_Post_Tags_Table.sql
```

### Convenções

- Prefixo `V` + número sequencial + `__` + descrição
- Use snake_case na descrição
- Use descrições descritivas: `Add_User_Avatar`

### Regras

- **Nunca altere migrations já executadas**
- **Sempre crie nova migration para alterações**
- **Use IF NOT EXISTS para idempotência**
- **Teste migrations em ambiente de desenvolvimento**

### Exemplo

```sql
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE
);

CREATE INDEX idx_users_email ON users(email);
ANALYZE users;
```

## Skills Recomendadas

- **postgres-best-practices**: Regras detalhadas de otimização PostgreSQL
- **postgresql-optimization**: Workflow completo de otimização
- **database-design**: Design de schema e modelagem de dados
- **sql-optimization-patterns**: Otimização de queries SQL
- **database-optimizer**: Análise de performance

## Módulos Relacionados

- **backend-core.md**: Princípios fundamentais e estrutura
- **backend-modulith.md**: Spring Modulith e eventos
- **backend-api.md**: API REST e controllers
- **backend-testing.md**: Testes com Testcontainers
- **backend-security.md**: Segurança e validação

## Docs Oficiais

- [PostgreSQL Documentation](https://www.postgresql.org/docs/)
- [Spring Data JPA](https://docs.spring.io/spring-data/jpa/reference/)
- [HikariCP](https://github.com/brettwooldridge/HikariCP)
- [Flyway](https://flywaydb.org/documentation/)
- [Supabase PostgreSQL Best Practices](https://supabase.com/docs/guides/database/postgres/overview)
