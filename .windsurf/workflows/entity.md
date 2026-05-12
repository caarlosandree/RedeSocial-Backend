---
description: Cria nova entidade JPA com repository seguindo padrões do projeto
---

# Workflow: Criar Entidade JPA

## Passo 1: Criar entidade
Crie classe em `src/main/java/br/com/api/socialgoose/modules/{modulo}/model/`

### Anotações obrigatórias
```java
@Entity
@Table(name = "nome_tabela")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Post {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;
    
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
```

## Passo 2: Criar repository
Crie interface em `src/main/java/br/com/api/socialgoose/modules/{modulo}/repository/`

```java
@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    
    @Query("SELECT p FROM Post p LEFT JOIN FETCH p.user WHERE p.id = :id")
    Optional<Post> findByIdWithUser(@Param("id") Long id);
    
    Page<Post> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}
```

## Passo 3: Criar migration correspondente
Use workflow `/migration` para criar tabela no banco

## Passo 4: Criar DTOs (opcional)
Criar request/response DTOs em `dto/` package

## Passo 5: Criar testes
Criar teste unitário em `src/test/java/.../modules/{modulo}/repository/`

## Passo 6: Commit
Use escopo do módulo (user, post, comment, etc):
```
feat(post): adiciona entidade Post com repository

- Cria entidade Post com JPA annotations
- Implementa PostRepository com queries customizadas
- Adiciona migration V{N}__Create_Post_Table.sql
- Inclui testes unitários
```

## Skills Recomendados
- spring-data-jpa
- postgres-best-practices
- database-design
