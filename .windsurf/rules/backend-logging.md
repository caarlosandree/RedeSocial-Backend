# Sistema de Logging de Nível Produção

## Decisões Técnicas

### 1. Stack e Padrão
- **SLF4J + Logback**: Padrão de facto no ecossistema Spring Boot
- **Logback-spring.xml**: Configuração centralizada por profile (dev/test/prod)
- **LogstashEncoder**: JSON estruturado para produção (integração com ELK/Graylog)
- **MDC (Mapped Diagnostic Context)**: Propagação de contexto (loggerId, userId, operation)

### 2. Estrutura dos Logs

#### Campos Obrigatórios
- **timestamp**: ISO-8601 com timezone UTC
- **level**: INFO, WARN, ERROR, DEBUG
- **serviceName**: "socialGoose" (configurado no MDC)
- **environment**: dev/test/prod (do profile Spring)
- **thread**: Nome da thread
- **logger**: Nome completo da classe logger
- **loggerId**: UUID curto (8 chars) gerado por request
- **requestId**: Igual ao loggerId para tracing
- **userId**: Header X-User-Id quando disponível
- **operation**: Método HTTP + URI (ex: POST /api/users)
- **duration**: Tempo em ms (quando aplicável)
- **message**: Mensagem mascarada automaticamente
- **stacktrace**: Apenas em erros (exceto tipo e mensagem resumida)

### 3. loggerId e Correlação

#### Geração
- UUID curto (8 caracteres) para legibilidade
- Gerado no `LoggingMDCFilter` (highest precedence)
- Recupera de headers X-Logger-Id ou X-Correlation-ID para tracing distribuído

#### Propagação
- Via MDC (Mapped Diagnostic Context)
- Automático em toda thread da request
- Limpeza garantida no `finally` do filtro

#### Uso em Async
- Propagado automaticamente pelo Spring para operações @Async
- Para threads manuais, usar `MDC.getCopyOfContextMap()` e `MDC.setContextMap()`

### 4. Cores e Legibilidade (Dev)

#### Configuração de Cores
```xml
%highlight(%-5level)    - INFO (verde), WARN (amarelo), ERROR (vermelho), DEBUG (ciano)
%cyan([%thread])        - Thread em ciano
%green([%X{loggerId}])  - loggerId em verde
%magenta(%logger{36})   - Logger em magenta
```

#### Layout Limpo
```
2025-05-12 12:27:45.123 INFO  [http-nio-8080-exec-1] [a1b2c3d4] b.a.s.UserService - User created successfully
```

### 5. Segurança e Privacidade

#### Mascaramento Automático
- **Passwords**: `password=****`
- **Tokens**: `token=****`
- **E-mails**: `***@***.***`
- **Telefones**: `***-***-****`
- **CPF**: `***.***.***-**`
- **CNPJ**: `**.***.***/****-**`
- **Cartões**: `****-****-****-****`
- **JWT**: `eyJ*****.eyJ*****.*****`

#### Regras SQL
- **Desabilitado por padrão**: `org.hibernate.SQL: WARN/ERROR`
- **Nunca em produção**: Somente ERROR no profile prod
- **Troubleshooting controlado**: Editar logback-spring.xml temporariamente
- **Nunca usar show-sql**: Via application.yml (removido)

#### Sanitização de Exceções
- Tipo da exceção: mantido
- Mensagem: mascarada automaticamente
- Stacktrace: completa, mas sem dados sensíveis na mensagem

### 6. Níveis por Ambiente

#### Development (dev)
- **Root**: INFO
- **Aplicação**: DEBUG
- **Spring Security**: DEBUG
- **SQL**: WARN (nunca INFO/DEBUG)
- **Cores**: Habilitadas
- **Formato**: Legível humano

#### Test (test)
- **Root**: WARN
- **Aplicação**: INFO
- **Spring**: WARN
- **SQL**: WARN
- **Cores**: Desabilitadas
- **Formato**: Limpo, sem ruído

#### Production (prod)
- **Root**: WARN
- **Aplicação**: INFO
- **Spring**: WARN
- **SQL**: ERROR (nunca abaixo)
- **Cores**: Desabilitadas
- **Formato**: JSON estruturado (LogstashEncoder)
- **AsyncAppender**: Habilitado (queueSize=1024)

### 7. Tratamento de Erros

#### Padrão StructuredLogger
```java
logger.error("Operation failed", "USER_NOT_FOUND", context, exception);
```

#### Campos em Erros
- **errorCode**: Identificador único do erro
- **message**: Mensagem mascarada e segura
- **exception**: Tipo e mensagem resumida
- **loggerId**: Para correlação
- **context**: Mapa com contexto adicional

### 8. Performance

#### Placeholders
- **Correto**: `logger.info("User {} logged in", userId)`
- **Incorreto**: `logger.info("User " + userId + " logged in")`

#### AsyncAppender (Produção)
- **queueSize**: 1024 (fila de logs assíncronos)
- **discardingThreshold**: 0 (nunca descartar logs)
- **neverBlock**: true (não bloquear threads)
- **Benefício**: Zero overhead de I/O na thread principal

#### Overhead Mínimo
- Lazy evaluation de mensagens (SLF4J)
- MDC limpo no fim da request
- Sem concatenação de strings

## Arquivos Criados

1. **SensitiveDataMask.java**: Mascaramento automático de dados sensíveis
2. **LoggingMDCFilter.java**: Filtro para gerar/propagar loggerId via MDC
3. **StructuredLoggingLayout.java**: Layout customizado para JSON estruturado
4. **StructuredLogger.java**: Logger estruturado com medição de duração
5. **logback-spring.xml**: Configuração centralizada por profile

## Modificações

1. **build.gradle**: Adicionado `logstash-logback-encoder:7.4`
2. **application.yml**: Removida configuração de logging (agora via logback-spring.xml)
3. **application.yml**: Removido `show-sql=true` no profile dev

## Checklist de Validação

### ✅ loggerId Presente
- [ ] Filtro `LoggingMDCFilter` está registrado como bean
- [ ] loggerId aparece em todos os logs via `%X{loggerId}`
- [ ] loggerId é limpo no `finally` do filtro
- [ ] loggerId é propagado para operações async

### ✅ Sem SQL Visível
- [ ] `org.hibernate.SQL` está em WARN/ERROR em todos os profiles
- [ ] `show-sql` está `false` em application.yml
- [ ] `format_sql` está `false` em application.yml
- [ ] Comentários explicam como habilitar temporariamente para troubleshooting

### ✅ Sem Dados Sensíveis
- [ ] `SensitiveDataMask.mask()` é chamado em todas as mensagens
- [ ] Senhas são mascaradas como `****`
- [ ] Tokens são mascarados como `****`
- [ ] E-mails são mascarados como `***@***.***`
- [ ] CPF/CNPJ são mascarados parcialmente
- [ ] Exceções têm mensagens mascaradas

### ✅ Cores no Dev
- [ ] Profile dev usa `%highlight()` para níveis
- [ ] INFO aparece em verde
- [ ] WARN aparece em amarelo
- [ ] ERROR aparece em vermelho
- [ ] DEBUG aparece em ciano

### ✅ JSON Estruturado em Produção
- [ ] Profile prod usa `LogstashEncoder`
- [ ] Campos JSON incluem timestamp, level, serviceName, environment
- [ ] MDC é incluído automaticamente (`includeMdc=true`)
- [ ] AsyncAppender está habilitado

### ✅ Níveis por Ambiente
- [ ] dev: INFO root, DEBUG aplicação, DEBUG security
- [ ] test: WARN root, INFO aplicação, WARN security
- [ ] prod: WARN root, INFO aplicação, WARN security

### ✅ Performance
- [ ] Uso de placeholders `{}` em vez de concatenação
- [ ] AsyncAppender configurado em produção
- [ ] MDC limpo no fim da request
- [ ] Sem logs desnecessários em produção

## Como Usar

### Logging Básico
```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

private static final Logger logger = LoggerFactory.getLogger(MyService.class);

logger.info("User {} created", userId);
logger.error("Operation failed", exception);
```

### StructuredLogger (Recomendado)
```java
import br.com.api.socialgoose.shared.logging.StructuredLogger;

private static final StructuredLogger logger = StructuredLogger.create(MyService.class);

logger.info("User created", Map.of("userId", userId, "email", email));
logger.error("User creation failed", "USER_CREATION_ERROR", context, exception);

// Com medição de duração
logger.withDuration("userCreation", () -> userService.createUser(user));
```

### Acesso ao loggerId
```java
String loggerId = MDC.get("loggerId");
```

### Habilitar SQL Temporariamente (Emergência)
Editar `logback-spring.xml` no profile dev:
```xml
<logger name="org.hibernate.SQL" level="DEBUG" additivity="false"/>
```
⚠️ Reverter imediatamente após troubleshooting!

## Integração com Observabilidade

### OpenTelemetry
- `traceId` e `spanId` são automaticamente incluídos via MDC
- Integrado com `spring-boot-starter-opentelemetry`
- Sampling probability: 1.0 (100% em produção)

### Actuator
- Endpoint `/actuator/loggers` exposto para alterar níveis em runtime
- Use para debugging sem restart:
```bash
curl -X POST http://localhost:8080/actuator/loggers/br.com.api.socialgoose \
  -H "Content-Type: application/json" \
  -d '{"configuredLevel": "DEBUG"}'
```

## Próximos Passos Opcionais

1. **Appender de Arquivo**: Adicionar RollingFileAppender para persistência
2. **Syslog/Graylog**: Configurar appender remoto para centralização
3. **Alertas**: Integrar com PagerDuty/DataDog baseado em nível ERROR
4. **Rate Limiting**: Limitar logs de alta frequência em produção
5. **Sampling**: Implementar sampling para logs de DEBUG em produção
