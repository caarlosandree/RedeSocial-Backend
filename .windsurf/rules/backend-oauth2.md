---
trigger: model_decision
description: Regras para OAuth2: Authorization Server, Client Credentials, Resource Server, JWT, tokens e fluxos de autenticação.
globs: 
---

# Regras de Desenvolvimento - OAuth2

## Visão Geral

Spring Security OAuth2 fornece:
- **Authorization Server**: emissão de tokens
- **Resource Server**: proteção de APIs
- **Client Credentials**: autenticação de clientes
- **JWT Tokens**: autenticação stateless
- **Multiple Grant Types**: diferentes fluxos de autorização

## Configuração

### Dependências

```gradle
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-security'
    implementation 'org.springframework.boot:spring-boot-starter-security-oauth2-authorization-server'
    implementation 'org.springframework.boot:spring-boot-starter-security-oauth2-resource-server'
    implementation 'org.springframework.boot:spring-boot-starter-oauth2-client'
    implementation 'com.nimbusds:nimbus-jose-jwt'
}
```

## Authorization Server

### Configuração

```java
@Configuration
@EnableAuthorizationServer
public class AuthorizationServerConfig {

    @Bean
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        OAuth2AuthorizationServerConfiguration.applyDefaultSecurity(http);
        http.getConfigurer(OAuth2AuthorizationServerConfigurer.class).oidc(Customizer.withDefaults());
        http.oauth2ResourceServer(resourceServer -> resourceServer.jwt(Customizer.withDefaults()));
        return http.formLogin(Customizer.withDefaults()).build();
    }

    @Bean
    public RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbcTemplate) {
        RegisteredClient client = RegisteredClient.withId(UUID.randomUUID().toString())
            .clientId("socialgoose-client")
            .clientSecret("{noop}secret")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
            .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
            .redirectUri("http://127.0.0.1:8080/login/oauth2/code/socialgoose-client")
            .scope(OidcScopes.OPENID).scope(OidcScopes.PROFILE).scope("read").scope("write")
            .tokenSettings(TokenSettings.builder()
                .accessTokenTimeToLive(Duration.ofMinutes(30))
                .refreshTokenTimeToLive(Duration.ofDays(7))
                .build())
            .build();
        JdbcRegisteredClientRepository repo = new JdbcRegisteredClientRepository(jdbcTemplate);
        repo.save(client);
        return repo;
    }

    @Bean
    public JWKSource<SecurityContext> jwkSource(KeyPair keyPair) {
        RSAKey rsaKey = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
            .privateKey((RSAPrivateKey) keyPair.getPrivate())
            .keyID(UUID.randomUUID().toString()).build();
        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }

    @Bean
    public KeyPair keyPair() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        return gen.generateKeyPair();
    }
}
```

## Resource Server

### Configuração

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class ResourceServerConfig {

    @Bean
    public SecurityFilterChain resourceServerSecurityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/public/**").permitAll()
                .requestMatchers("/api/v1/users/**").hasAuthority("SCOPE_read")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.decoder(jwtDecoder())
                    .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter converter = new JwtGrantedAuthoritiesConverter();
        converter.setAuthorityPrefix("SCOPE_");
        converter.setAuthoritiesClaimName("scope");
        JwtAuthenticationConverter authConverter = new JwtAuthenticationConverter();
        authConverter.setJwtGrantedAuthoritiesConverter(converter);
        return authConverter;
    }

    @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}")
    private String jwkSetUri;
}
```

## Client OAuth2

### Configuração

```java
@Configuration
public class OAuth2ClientConfig {

    @Bean
    public OAuth2AuthorizedClientManager authorizedClientManager(
            ClientRegistrationRepository clientRegistrationRepository,
            OAuth2AuthorizedClientRepository authorizedClientRepository) {
        
        OAuth2AuthorizedClientProvider provider = OAuth2AuthorizedClientProviderBuilder.builder()
            .authorizationCode().refreshToken().clientCredentials().build();
        
        DefaultOAuth2AuthorizedClientManager manager = 
            new DefaultOAuth2AuthorizedClientManager(clientRegistrationRepository, authorizedClientRepository);
        manager.setAuthorizedClientProvider(provider);
        return manager;
    }
}
```

## Custom Claims

```java
@Component
public class CustomTokenCustomizer implements OAuth2TokenCustomizer<JwtEncodingContext> {

    @Override
    public void customize(JwtEncodingContext context) {
        if (context.getTokenType() == OAuth2TokenType.ACCESS_TOKEN) {
            Authentication principal = context.getPrincipal();
            if (principal instanceof OAuth2UserAuthenticationToken oauth2Token) {
                OAuth2User oauth2User = oauth2Token.getPrincipal();
                context.getClaims().claim("user_id", oauth2User.getAttribute("user_id"));
                context.getClaims().claim("email", oauth2User.getAttribute("email"));
            }
        }
    }
}
```

## Validação de Tokens

```java
@Service
public class TokenValidationService {

    private final JwtDecoder jwtDecoder;

    public boolean validateToken(String token) {
        try {
            Jwt jwt = jwtDecoder.decode(token);
            return !jwt.getExpiresAt().isBefore(Instant.now());
        } catch (JwtException e) {
            return false;
        }
    }
}
```

## Configuração application.properties

```properties
# Authorization Server
spring.security.oauth2.authorizationserver.issuer=http://localhost:9000

# Resource Server
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:9000
spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:9000/.well-known/jwks.json

# Client
spring.security.oauth2.client.registration.socialgoose-client.client-id=socialgoose-client
spring.security.oauth2.client.registration.socialgoose-client.client-secret=secret
spring.security.oauth2.client.registration.socialgoose-client.authorization-grant-type=authorization_code
spring.security.oauth2.client.registration.socialgoose-client.scope=openid,profile,read,write
```

## Boas Práticas

### Segurança
- HTTPS em produção, validar tokens, rate limiting
- Refresh tokens com expiração curta, revogação quando necessário
- PKCE para clientes públicos, consentimento explícito

### Performance
- Cache de chaves públicas, tokens JWT stateless
- Caching de tokens, minimizar tamanho

### Escalabilidade
- Redis para revogação, clustering, load balancing
- Monitorar emissão de tokens

## Skills Recomendadas

- **auth-implementation-patterns**: Padrões avançados de autenticação
- **spring-boot**: Configuração Spring Boot Security

## Módulos Relacionados

- **backend-core.md**: Princípios fundamentais
- **backend-security.md**: Segurança e validação
- **backend-websocket.md**: WebSocket com OAuth2
- **backend-modulith.md**: Spring Modulith