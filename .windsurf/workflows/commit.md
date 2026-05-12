---
description: Cria commit seguindo regras de Conventional Commits do projeto
---

# Workflow: Criar Commit

## Passo 1: Verificar alterações
```bash
git status
git diff
```

## Passo 2: Escolher tipo de commit
- `feat`: Nova funcionalidade
- `fix`: Correção de bug
- `refactor`: Refatoração
- `style`: Formatação
- `docs`: Documentação
- `test`: Testes
- `chore`: Manutenção
- `perf`: Performance
- `ci`: CI/CD
- `build`: Build

## Passo 3: Escolher escopo (se aplicável)
Escopos disponíveis:
- `user`: Módulo de usuários
- `post`: Módulo de posts
- `comment`: Módulo de comentários
- `notification`: Módulo de notificações
- `auth`: Autenticação
- `graphql`: GraphQL
- `api`: API REST
- `db`: Banco de dados
- `config`: Configurações
- `deps`: Dependências
- `infra`: Infraestrutura

## Passo 4: Escrever mensagem

### Formato
```
<tipo>(<escopo>): <descrição curta>

<corpo detalhado (opcional)>

<rodapé (opcional)>
```

### Regras
- Descrição curta: máx 72 caracteres
- Use imperativo ("adiciona", "corrige")
- Sem ponto final
- Primeira letra minúscula
- **NUNCA** use Co-authored-by

## Passo 5: Commitar
```bash
git add .
git commit -m "feat(post): adiciona validação de conteúdo

- Valida tamanho mínimo e máximo de conteúdo
- Adiciona validação de palavras ofensivas
- Inclui testes unitários"
```

## Exemplos

### Simples
```
feat(user): adiciona validação de email
```

### Com corpo
```
fix(post): corrige bug na paginação

- Corrige offset calculation
- Adiciona testes de edge cases
- Melhora performance com index

Closes #45
```

### Database
```
db(migration): adiciona tabela de comentários

- Cria tabela comments com FK para posts e users
- Adiciona índices para performance
- Inclui trigger para updated_at automático
```

## Skills Recomendados
- commit
- rule-commit
