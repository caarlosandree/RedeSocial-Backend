---
trigger: model_decision
description: Regras para WebSocket: configuração, STOMP, mensagens em tempo real, autenticação e gerenciamento de sessões.
globs:
---

# Regras de Desenvolvimento - WebSocket

## Visão Geral

Este projeto usa **WebSocket com STOMP** para comunicação em tempo real. O WebSocket fornece:
- **Comunicação bidirecional**: Cliente e servidor podem enviar mensagens a qualquer momento
- **STOMP Protocol**: Protocolo de mensageria simples para WebSocket
- **Suporte a canais**: Pub/Sub pattern para mensagens
- **Autenticação integrada**: Integração com Spring Security
- **Gerenciamento de sessões**: Controle de conexões ativas

## Configuração

### Dependências Gradle

```gradle
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-websocket'
    implementation 'org.springframework.boot:spring-boot-starter-messaging'
    implementation 'org.springframework.boot:spring-boot-starter-security'
}
```

### Configuração WebSocket

```java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }
}
```

### Configuração de Segurança

```java
@Configuration
public class WebSocketSecurityConfig {

    @Bean
    public ChannelInterceptor authInterceptor(ChannelInterceptor authInterceptor) {
        return authInterceptor;
    }
}
```

## Estrutura de Arquivos

```
src/main/java/br/com/api/socialgoose/
  ├── config/
  │   ├── WebSocketConfig.java
  │   └── WebSocketSecurityConfig.java
  ├── modules/
  │   ├── notification/
  │   │   ├── NotificationWebSocketController.java
  │   │   └── NotificationMessageHandler.java
  │   └── chat/
  │       ├── ChatWebSocketController.java
  │       └── ChatMessageHandler.java
  └── shared/
      └── websocket/
          ├── WebSocketSecurityInterceptor.java
          └── WebSocketSessionManager.java
```

## STOMP Protocol

### Destinos de Mensagem

- **`/app`**: Prefixo para mensagens do cliente (métodos do controller)
- **`/topic`**: Prefixo para broadcast (todos os assinantes)
- **`/queue`**: Prefixo para mensagens unicast (usuário específico)
- **`/user`**: Prefixo para mensagens privadas (sessão do usuário)

### Exemplo de Uso

```java
@Controller
public class NotificationWebSocketController {

    @MessageMapping("/notification/send")
    @SendTo("/topic/notifications")
    public NotificationMessage sendNotification(NotificationMessage message) {
        return message;
    }

    @MessageMapping("/notification/private")
    @SendToUser("/queue/notifications")
    public NotificationMessage sendPrivateNotification(NotificationMessage message) {
        return message;
    }
}
```

## Controllers WebSocket

### MessageMapping

```java
@Controller
public class ChatWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final ChatService chatService;

    public ChatWebSocketController(
            SimpMessagingTemplate messagingTemplate,
            ChatService chatService) {
        this.messagingTemplate = messagingTemplate;
        this.chatService = chatService;
    }

    @MessageMapping("/chat/send")
    @SendTo("/topic/chat/{roomId}")
    public ChatMessage sendMessage(@DestinationVariable String roomId, ChatMessage message) {
        ChatMessage saved = chatService.saveMessage(roomId, message);
        return saved;
    }

    @MessageMapping("/chat/typing")
    public void handleTyping(@Header("simpUser") User user, TypingIndicator indicator) {
        String destination = "/topic/chat/" + indicator.getRoomId() + "/typing";
        messagingTemplate.convertAndSend(destination, new TypingIndicator(user.getName(), true));
    }
}
```

### SimpMessagingTemplate

```java
@Service
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public void sendNotificationToUser(Long userId, Notification notification) {
        messagingTemplate.convertAndSendToUser(
            userId.toString(),
            "/queue/notifications",
            notification
        );
    }

    public void broadcastNotification(Notification notification) {
        messagingTemplate.convertAndSend("/topic/notifications", notification);
    }
}
```

## Autenticação

### Interceptador de Autenticação

```java
@Component
public class WebSocketSecurityInterceptor implements ChannelInterceptor {

    private final JwtTokenProvider tokenProvider;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = accessor.getFirstNativeHeader("Authorization");
            
            if (token != null && tokenProvider.validateToken(token)) {
                User user = tokenProvider.getUserFromToken(token);
                accessor.setUser(new StompPrincipal(user.getId().toString()));
            } else {
                throw new AuthenticationCredentialsNotFoundException("Token inválido");
            }
        }

        return message;
    }
}

class StompPrincipal implements Principal {
    private final String name;

    public StompPrincipal(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }
}
```

### Autenticação no Cliente

```javascript
const socket = new SockJS('/ws');
const stompClient = Stomp.over(socket);

const headers = {
    'Authorization': 'Bearer ' + token
};

stompClient.connect(headers, function(frame) {
    console.log('Conectado: ' + frame);
    
    stompClient.subscribe('/topic/notifications', function(message) {
        console.log('Notificação recebida:', JSON.parse(message.body));
    });
});
```

## Gerenciamento de Sessões

### SessionManager

```java
@Component
public class WebSocketSessionManager {

    private final Map<String, String> userSessions = new ConcurrentHashMap<>();

    public void registerSession(String userId, String sessionId) {
        userSessions.put(userId, sessionId);
    }

    public void removeSession(String sessionId) {
        userSessions.values().remove(sessionId);
    }

    public String getSessionId(String userId) {
        return userSessions.get(userId);
    }

    public boolean isUserOnline(String userId) {
        return userSessions.containsKey(userId);
    }
}
```

### EventListener de Conexão

```java
@Component
public class WebSocketEventListener {

    private final WebSocketSessionManager sessionManager;

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String userId = accessor.getUser().getName();
        String sessionId = accessor.getSessionId();
        sessionManager.registerSession(userId, sessionId);
    }

    @EventListener
    public void handleSessionDisconnected(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        sessionManager.removeSession(sessionId);
    }
}
```

## Tipos de Mensagem

### DTOs de Mensagem

```java
@Data
public class NotificationMessage {
    private Long id;
    private Long userId;
    private String title;
    private String message;
    private LocalDateTime createdAt;
    private boolean read;
}

@Data
public class ChatMessage {
    private Long id;
    private Long roomId;
    private Long senderId;
    private String senderName;
    private String content;
    private LocalDateTime createdAt;
}

@Data
public class TypingIndicator {
    private String userId;
    private String userName;
    private boolean isTyping;
}
```

## Boas Práticas

### Performance

- **Use conexões WebSocket apenas quando necessário**
- **Implemente heartbeat para detectar conexões mortas**
- **Limite tamanho de mensagens**
- **Use batching para múltiplas mensagens**
- **Implemente reconnection no cliente**

### Segurança

- **Valide todas as mensagens recebidas**
- **Sanitize conteúdo de mensagens**
- **Implemente rate limiting**
- **Use autenticação em todas as conexões**
- **Valide permissões antes de enviar mensagens**

### Escalabilidade

- **Use message brokers externos (RabbitMQ, Kafka) para produção**
- **Implemente clustering para múltiplas instâncias**
- **Use Redis para compartilhar sessões**
- **Monitorar número de conexões ativas**

## Configuração application.properties

```properties
# WebSocket
spring.websocket.enabled=true

# STOMP
spring.websocket.message-broker.relay.enabled=false
spring.websocket.message-broker.relay.host=localhost
spring.websocket.message-broker.relay.port=61613

# Heartbeat
spring.websocket.message-broker.heartbeat.send-interval=10000
spring.websocket.message-broker.heartbeat.receive-interval=10000

# SockJS
spring.websocket.sockjs.client-library-url=https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js
```

## Testes

### Testes de WebSocket

```java
@SpringBootTest
@AutoConfigureWebMvc
class WebSocketControllerTest {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Test
    void shouldSendMessageToTopic() {
        ChatMessage message = new ChatMessage("Hello", "user1");
        messagingTemplate.convertAndSend("/topic/chat/1", message);
        // Verificar mensagem recebida
    }
}
```

## Skills Recomendadas

Quando esta regra for ativada, as seguintes skills são as mais adequadas para auxiliar no desenvolvimento:

- **websocket-patterns**: Para padrões avançados de WebSocket e comunicação em tempo real
- **spring-boot**: Para configuração específica do Spring Boot WebSocket

## Módulos Relacionados

Para regras relacionadas, consulte:

- **backend-core.md**: Princípios fundamentais e estrutura de pastas
- **backend-security.md**: Segurança e autenticação
- **backend-oauth2.md**: OAuth2 para autenticação de WebSocket
- **backend-modulith.md**: Spring Modulith para arquitetura modular
