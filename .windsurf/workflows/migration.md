---
description: Cria nova migration Flyway seguindo as regras de PostgreSQL do projeto
---

# Workflow: Criar Migration Flyway

## Passo 1: Identificar número da migration
Liste as migrations existentes em `src/main/resources/db/migration/` para determinar o próximo número:
```bash
ls src/main/resources/db/migration/
```

## Passo 2: Criar arquivo de migration
Crie novo arquivo com formato `V{N}__{descricao}.sql`:
- Use snake_case na descrição
- Seja descritivo: `Add_User_Avatar.sql`, `Create_Post_Tags_Table.sql`
- Exemplo: `V4__Add_Post_Likes_Table.sql`

## Passo 3: Escrever SQL seguindo regras PostgreSQL

### Schema Design
- Use `BIGSERIAL GENERATED ALWAYS AS IDENTITY` para PKs
- Use `TIMESTAMPTZ` para event time
- Use `NUMERIC` para dinheiro
- Use `TEXT` para strings
- Use `NOT NULL` onde semanticamente necessário
- Use snake_case sem aspas para identificadores

### Foreign Keys e Índices
```sql
CREATE TABLE IF NOT EXISTS posts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ÍNDICE FK MANUAL (OBRIGATÓRIO)
CREATE INDEX idx_posts_user_id ON posts(user_id);

-- Índices para colunas filtradas
CREATE INDEX idx_posts_created ON posts(created_at DESC);
```

### Finalizar migration
```sql
ANALYZE nome_tabela;
```

## Passo 4: Validar migration
Rode a migration localmente:
```bash
./gradlew flywayMigrate
```

## Passo 5: Commit
Use escopo `db`:
```
db(migration): adiciona tabela de likes

- Cria tabela likes com FK para posts e users
- Adiciona índices para performance
- Inclui trigger para updated_at automático
```

## Skills Recomendados
- postgres-best-practices
- postgresql-optimization
- database-design
