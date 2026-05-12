---
description: Build e verificação do projeto Spring Boot
---

# Workflow: Build do Projeto

## Passo 1: Limpar build anterior
```bash
./gradlew clean
```

## Passo 2: Build completo
```bash
./gradlew build
```

## Passo 3: Verificar relatório
Relatório gerado em `build/reports/build-report.html`

## Passo 4: Rodar aplicação localmente
```bash
./gradlew bootRun
```

## Passo 5: Verificar health check
```bash
curl http://localhost:8080/actuator/health
```

## Build com perfil específico
```bash
./gradlew bootRun --args='--spring.profiles.active=prod'
```

## Gerar código GraphQL
```bash
./gradlew generateJava
```

## Verificar dependências
```bash
./gradlew dependencies
```

## Atualizar dependências
```bash
./gradlew dependencyUpdates
```

## Skills Recomendados
- gradle
- spring-boot
- build-optimization
