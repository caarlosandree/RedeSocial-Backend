---
description: Cria novo módulo Spring Modulith com estrutura completa
---

# Workflow: Criar Módulo Spring Modulith

## Passo 1: Criar estrutura de pacotes
```
src/main/java/br/com/api/socialgoose/modules/{modulo}/
├── model/          # Entidades JPA
├── repository/     # Repositories JPA
├── service/        # Services de negócio
├── controller/     # REST Controllers
├── dto/            # DTOs (request/response)
└── config/         # Configurações específicas do módulo
```

## Passo 2: Criar entidade principal
Use workflow `/entity` para criar entidade JPA

## Passo 3: Criar service
```java
@Service
@Transactional
public class PostService {
    
    private final PostRepository postRepository;
    
    public PostService(PostRepository postRepository) {
        this.postRepository = postRepository;
    }
    
    public Post createPost(CreatePostRequest request) {
        Post post = Post.builder()
            .userId(request.getUserId())
            .content(request.getContent())
            .build();
        return postRepository.save(post);
    }
}
```

## Passo 4: Criar controller (opcional)
```java
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {
    
    private final PostService postService;
    
    @PostMapping
    public ResponseEntity<PostResponse> createPost(@RequestBody CreatePostRequest request) {
        Post post = postService.createPost(request);
        return ResponseEntity.ok(PostResponse.from(post));
    }
}
```

## Passo 5: Criar eventos (opcional)
```java
public interface PostEvents {
    record PostCreated(Long postId, Long userId) {}
}

@Service
public class PostService {
    
    private final ApplicationEventPublisher eventPublisher;
    
    public Post createPost(CreatePostRequest request) {
        Post post = postRepository.save(...);
        eventPublisher.publishEvent(new PostEvents.PostCreated(post.getId(), post.getUserId()));
        return post;
    }
}
```

## Passo 6: Criar testes
Criar testes em `src/test/java/.../modules/{modulo}/`

## Passo 7: Commit
Use escopo do módulo:
```
feat(post): cria módulo de posts

- Implementa entidade Post com repository
- Cria PostService com lógica de negócio
- Adiciona PostController com endpoints REST
- Implementa eventos PostCreated
- Inclui testes unitários e integração
```

## Skills Recomendados
- spring-modulith
- spring-data-jpa
- backend-architect
