---
description: Cria novo schema GraphQL e resolver
---

# Workflow: Criar Schema GraphQL

## Passo 1: Criar schema
Crie arquivo em `src/main/resources/graphql-client/`

```graphql
type Post {
    id: ID!
    content: String!
    createdAt: String!
    user: User!
}

type Query {
    posts(limit: Int, offset: Int): [Post!]!
    post(id: ID!): Post
}

type Mutation {
    createPost(content: String!): Post!
}
```

## Passo 2: Gerar código Java
O plugin DGS gera automaticamente as classes em `br.com.api.socialgoose.codegen`

```bash
./gradlew generateJava
```

## Passo 3: Criar DataFetcher
Crie em `src/main/java/br/com/api/socialgoose/modules/{modulo}/graphql/`

```java
@Controller
public class PostDataFetcher {
    
    private final PostService postService;
    
    @DgsQuery
    public List<Post> posts(@InputArgument Integer limit, @InputArgument Integer offset) {
        return postService.findAll(limit, offset);
    }
    
    @DgsMutation
    public Post createPost(@InputArgument String content) {
        return postService.createPost(content);
    }
}
```

## Passo 4: Criar testes GraphQL
```java
@DgsTest
class PostDataFetcherTest {
    
    @DgsQuery
    List<Post> posts() {
        // teste
    }
}
```

## Passo 5: Commit
Use escopo `graphql`:
```
feat(graphql): adiciona schema de posts

- Cria schema Post com queries e mutations
- Implementa PostDataFetcher com DGS
- Adiciona testes GraphQL
```

## Skills Recomendados
- graphql-architect
- spring-graphql
- dgs-framework
