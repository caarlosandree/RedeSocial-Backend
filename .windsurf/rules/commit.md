---
trigger: model_decision
description: Regras e padrões para criação de mensagens de commit seguindo Conventional Commits para o projeto SocialGoose (Spring Boot backend). Tipos de commit, escopos por módulo, estrutura de mensagens e boas práticas.
globs: ["**/*.java", "**/build.gradle", "**/application.properties", "**/*.sql"]
---
# Regras de Commit - SocialGoose

## Regra absoluta: sem Co-authored-by

**Nunca** adicione linhas `Co-authored-by:` (ou qualquer variação, ex.: `Co-authored-by: Cursor <cursoragent@cursor.com>`) nas mensagens de commit. Commits deste repositório não devem conter co-autoria em rodapé. Esta regra é obrigatória para todos os commits.

## Formato de Mensagem de Commit

Siga o padrão **Conventional Commits** com mensagens em português brasileiro:

```
<tipo>(<escopo>): <descrição curta>

<corpo detalhado (opcional)>

<rodapé (opcional)>
```

## Tipos de Commit

Use os seguintes tipos de commit:

- **feat**: Nova funcionalidade
- **fix**: Correção de bug
- **refactor**: Refatoração de código (sem mudança de funcionalidade)
- **style**: Mudanças de formatação (espaços, indentação, etc.)
- **docs**: Mudanças na documentação
- **test**: Adição ou correção de testes
- **chore**: Tarefas de manutenção (dependências, build, etc.)
- **perf**: Melhorias de performance
- **ci**: Mudanças em CI/CD
- **build**: Mudanças no sistema de build

## Escopos por Módulo

Escopos específicos para o projeto SocialGoose (Spring Modulith):

| Escopo | Descrição | Caminhos |
|--------|-----------|----------|
| **user** | Módulo de usuários | `src/main/java/.../modules/user/` |
| **post** | Módulo de posts | `src/main/java/.../modules/post/` |
| **comment** | Módulo de comentários | `src/main/java/.../modules/comment/` |
| **notification** | Módulo de notificações | `src/main/java/.../modules/notification/` |
| **auth** | Autenticação e autorização | `src/main/java/.../security/` |
| **graphql** | GraphQL schemas e resolvers | `src/main/resources/graphql/`, `src/main/java/.../graphql/` |
| **api** | API REST controllers | `src/main/java/.../controller/` |
| **db** | Banco de dados e migrations | `src/main/resources/db/migration/` |
| **config** | Configurações globais | `src/main/java/.../config/` |
| **deps** | Dependências (build.gradle) | `build.gradle` |
| **infra** | Infraestrutura (Docker, CI) | `Dockerfile`, `.github/` |

## Estrutura da Mensagem

### Descrição Curta (Obrigatória)
- Máximo de 72 caracteres
- Use imperativo ("adiciona", "corrige", "melhora")
- Sem ponto final
- Primeira letra minúscula

### Corpo Detalhado (Recomendado para mudanças complexas)
- Explique **o quê** e **por quê**, não **como**
- Use bullet points para listar mudanças principais
- Seja específico sobre arquivos/componentes afetados
- Mencione módulos Spring Modulith quando aplicável

### Rodapé (Opcional)
- Referência a issue: `#123`
- Breaking changes: `BREAKING CHANGE: descrição`

## Exemplos

### Commit Simples
```
feat(user): adiciona validação de email
```

### Commit com Escopo
```
fix(post): corrige bug na paginação de posts
```

### Commit Detalhado
```
feat(post): adiciona suporte a mídia em posts

- Permite upload de imagens e vídeos
- Implementa validação de tipos de arquivo
- Adiciona limites de tamanho

Closes #45
```

### Commit de Database
```
db(migration): adiciona tabela de comentários

- Cria tabela comments com FK para posts e users
- Adiciona índices para performance
- Inclui trigger para updated_at automático
```

### Commit de Refatoração
```
refactor(auth): simplifica lógica de OAuth2

- Extrai TokenValidationService
- Melhora tratamento de erros
- Adiciona testes unitários
```

### Commit de Configuração
```
config(db): ajusta connection pool HikariCP

- Aumenta maximum-pool-size para 50 em produção
- Configura SSL obrigatório
- Otimiza timeouts
```

## Boas Práticas

1. **Seja Descritivo**: A mensagem deve deixar claro o que foi alterado e por quê
2. **Use Escopos Apropriados**: Mencione o módulo Spring Modulith afetado
3. **Seja Específico**: Mencione arquivos, componentes ou funcionalidades principais
4. **Use Imperativo**: "adiciona" ao invés de "adicionado" ou "adicionando"
5. **Uma Mudança Lógica por Commit**: Evite misturar funcionalidades não relacionadas
6. **Mencione Breaking Changes**: Se houver, indique claramente no corpo do commit

## Quando Usar Corpo Detalhado

Use corpo detalhado quando:
- O commit afeta múltiplos arquivos/componentes
- A mudança é complexa e precisa de contexto
- A descrição curta não é suficiente para entender o escopo
- Envolvem migrations de banco de dados

## Branches

```
feature/nome-da-feature
fix/nome-do-bug
hotfix/correcao-urgente
release/v1.0.0
```

## Skills Recomendadas

Quando esta regra for ativada, as seguintes skills são as mais adequadas:

- **commit**: Para criação de mensagens de commit seguindo Conventional Commits
- **rule-commit**: Para regras específicas de commits do projeto

## Checklist Antes de Commitar

- [ ] Mensagem segue o padrão Conventional Commits
- [ ] Escopo apropriado é usado quando necessário
- [ ] Descrição curta é clara e objetiva (máx. 72 caracteres)
- [ ] Corpo detalhado está presente quando necessário
- [ ] Arquivos/componentes principais estão mencionados
- [ ] Breaking changes estão documentados (se houver)
- [ ] Código compila e testes passam (quando aplicável)
