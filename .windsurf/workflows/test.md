---
description: Roda testes com Testcontainers seguindo configuração do projeto
---

# Workflow: Rodar Testes

## Passo 1: Rodar todos os testes
```bash
./gradlew test
```

## Passo 2: Rodar testes específicos
```bash
./gradlew test --tests PostRepositoryTest
./gradlew test --tests "*ServiceTest"
```

## Passo 3: Rodar com coverage
```bash
./gradlew test jacocoTestReport
```

## Passo 4: Verificar relatório
Relatório gerado em `build/reports/tests/test/index.html`

## Testcontainers Configurados
O projeto já tem Testcontainers para:
- PostgreSQL
- RabbitMQ
- Redis
- Grafana

## Exemplo de teste com Testcontainers
```java
@DataJpaTest
@Testcontainers
class PostRepositoryTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");
    
    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
    
    @Autowired
    private PostRepository postRepository;
    
    @Test
    void shouldSavePost() {
        Post post = Post.builder()
            .userId(1L)
            .content("Test content")
            .build();
        
        Post saved = postRepository.save(post);
        assertThat(saved.getId()).isNotNull();
    }
}
```

## Skills Recomendados
- testcontainers
- spring-boot-test
- testing-patterns
