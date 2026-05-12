---
trigger: model_decision
description: Regras para GraphQL com Netflix DGS: schemas, resolvers, datafetchers, validação e integração com Spring Boot.
globs:
---

# Regras de Desenvolvimento - GraphQL (Netflix DGS)

## Visão Geral

Este projeto usa **Netflix DGS (Domain Graph Service)** para implementar GraphQL. O DGS fornece:
- **Code Generation**: Geração automática de código a partir de schemas
- **Federation**: Suporte a Apollo Federation para microsserviços
- **Spring Boot Integration**: Integração nativa com Spring Boot
- **Type Safety**: Tipagem forte em Java/Kotlin

## Configuração

### Dependências Gradle

```gradle
plugins {
    id 'com.netflix.dgs.codegen' version '8.3.0'
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-graphql'
    implementation 'com.netflix.graphql.dgs:graphql-dgs-spring-boot-starter'
}

generateJava {
    schemaPaths = ["${projectDir}/src/main/resources/graphql"]
    packageName = 'br.com.api.socialgoose.codegen'
    generateClient = true
}
```

### Estrutura de Arquivos

```
src/main/resources/graphql/
  ├── schema.graphqls              # Schema principal
  ├── user.graphqls                # Schema do módulo de usuários
  └── post.graphqls                # Schema do módulo de posts

src/main/java/br/com/api/socialgoose/
  ├── codegen/                     # Código gerado pelo DGS
  │   ├── types/
  │   └── DgsConstants.java
  └── modules/
      ├── user/
      │   ├── UserDgsResolver.java
      │   └── UserScalarResolver.java
      └── post/
          └── PostDgsResolver.java
```

## Schemas GraphQL

### Estrutura de Schema

```graphql
# user.graphqls
type User @key(fields: "id") {
  id: ID!
  email: String!
  username: String!
  createdAt: DateTime!
  posts: [Post!]!
}

input CreateUserInput {
  email: String!
  username: String!
  password: String!
}

type Mutation {
  createUser(input: CreateUserInput!): User!
}

type Query {
  user(id: ID!): User
  users: [User!]!
}

scalar DateTime
```

### Boas Práticas de Schema

- **Use PascalCase para tipos**: `User`, `Post`, `Comment`
- **Use camelCase para campos**: `email`, `username`, `createdAt`
- **Marque campos obrigatórios com `!`**: `id: ID!`
- **Use Input Types para mutations**: `CreateUserInput`, `UpdatePostInput`
- **Documente tipos e campos**: `"""Descrição do campo"""`
- **Versione schemas quando necessário**: `user_v1.graphqls`, `user_v2.graphqls`

## Datafetchers e Resolvers

### DGS Resolver

```java
@DgsComponent
public class UserDgsResolver {

    private final UserService userService;

    public UserDgsResolver(UserService userService) {
        this.userService = userService;
    }

    @DgsQuery
    public User user(@InputArgument String id) {
        return userService.findById(Long.valueOf(id));
    }

    @DgsQuery
    public List<User> users() {
        return userService.findAll();
    }

    @DgsMutation
    public User createUser(@InputArgument CreateUserInput input) {
        return userService.create(input);
    }
}
```

### Datafetchers para Campos Relacionados

```java
@DgsData(parentType = "User", field = "posts")
public List<Post> posts(DgsDataFetchingEnvironment dfe) {
    User user = dfe.getSource();
    return postService.findByUserId(user.getId());
}
```

### Scalar Customizado

```java
@DgsScalar(name = "DateTime")
public class DateTimeScalar implements Coercing<LocalDateTime, String> {

    @Override
    public String serialize(Object dataFetcherResult) {
        if (dataFetcherResult instanceof LocalDateTime dateTime) {
            return dateTime.toString();
        }
        return null;
    }

    @Override
    public LocalDateTime parseValue(Object input) {
        return LocalDateTime.parse(input.toString());
    }

    @Override
    public LocalDateTime parseLiteral(Object input) {
        return LocalDateTime.parse(((StringValue) input).getValue());
    }
}
```

## Validação

### Validação de Input

```java
@DgsMutation
public User createUser(@InputArgument @Valid CreateUserInput input) {
    return userService.create(input);
}

@Data
public class CreateUserInput {
    @NotBlank(message = "Email é obrigatório")
    @Email(message = "Email deve ser válido")
    private String email;

    @NotBlank(message = "Username é obrigatório")
    @Size(min = 3, max = 30, message = "Username deve ter entre 3 e 30 caracteres")
    private String username;

    @NotBlank(message = "Password é obrigatório")
    @Size(min = 8, message = "Password deve ter no mínimo 8 caracteres")
    private String password;
}
```

## Tratamento de Erros

### Custom DataFetcherExceptionHandler

```java
@Component
public class CustomDataFetcherExceptionHandler implements DataFetcherExceptionHandler {

    @Override
    public void handleExceptionHandler(Exception exception) {
        // Tratamento customizado de erros
    }

    @Override
    public void handleException(DataFetcherExceptionHandlerParameters handlerParameters) {
        Throwable exception = handlerParameters.getException();
        DataFetchingEnvironment environment = handlerParameters.getDataFetchingEnvironment();

        if (exception instanceof EntityNotFoundException) {
            handlerParameters.getExecutionContext().addError(
                GraphqlErrorBuilder.newError()
                    .message("Resource not found")
                    .build()
            );
        }
    }
}
```

## Federation

### Configuração de Federation

```graphql
# schema.graphqls
extend schema @link(url: "https://specs.apollo.dev/federation/v2.0", import: ["@key"])

type User @key(fields: "id") {
  id: ID!
  email: String!
}
```

### Entity Resolver para Federation

```java
@DgsEntityResolver(name = "User")
public User user(Map<String, Object> values) {
    Long id = Long.valueOf((String) values.get("id"));
    return userService.findById(id);
}
```

## Testes

### Testes de Resolvers

```java
@DgsTest
class UserDgsResolverTest {

    @DgsQuery("user")
    String user(String id) {
        return id;
    }

    @Test
    void shouldReturnUserById() {
        String result = user("123");
        assertEquals("123", result);
    }
}
```

### Testes de Queries

```java
@SpringBootTest
class GraphQLIntegrationTest {

    @Autowired
    private GraphQLTestTemplate graphQLTestTemplate;

    @Test
    void shouldExecuteQuery() throws IOException {
        GraphQLResponse response = graphQLTestTemplate.postForResource("graphql/user.graphql");
        assertTrue(response.isOk());
    }
}
```

## Boas Práticas

### Performance

- **Use DataLoader para N+1 problems**
- **Implemente caching quando apropriado**
- **Limite profundidade de queries**
- **Use @defer para queries complexas**

### DataLoader

```java
@DgsData(parentType = "User", field = "posts")
public CompletableFuture<List<Post>> posts(DgsDataFetchingEnvironment dfe, DataLoader<Long, List<Post>> dataLoader) {
    User user = dfe.getSource();
    return dataLoader.load(user.getId());
}
```

### Segurança

- **Valide todas as inputs**
- **Implemente rate limiting**
- **Use autenticação/autorização apropriada**
- **Limite complexidade de queries**

## Configuração application.properties

```properties
# GraphQL
spring.graphql.graphiql.enabled=true
spring.graphql.path=/graphql
spring.graphql.websocket.path=/graphql

# DGS
dgs.graphql.graphiql.enabled=true
dgs.graphql.path=/graphql
```

## Skills Recomendadas

Quando esta regra for ativada, as seguintes skills são as mais adequadas para auxiliar no desenvolvimento:

- **graphql-architect**: Para arquitetura GraphQL avançada, federation e performance
- **api-design-principles**: Para design de APIs e escolha entre REST/GraphQL

## Módulos Relacionados

Para regras relacionadas, consulte:

- **backend-core.md**: Princípios fundamentais e estrutura de pastas
- **backend-modulith.md**: Spring Modulith para arquitetura modular
- **backend-api.md**: API REST e controllers
- **backend-security.md**: Segurança e autenticação
- **backend-testing.md**: Testes de integração
