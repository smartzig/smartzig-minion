# Smartzig Minion

Projeto **Java 21 + Spring Boot 3.5.x** com integração Slack (envio e recepção). Arquitetura em dois módulos: **Messaging** (gateway) e **Activity** (atividades e cadastros), para escalar sem alterar código ao adicionar novos tipos de mensagem ou atividade.

---

## Stack

- **Java 21** · **Spring Boot 3.5.x**
- **Base package:** `com.smartzig.minion`
- Slack: Bot API, Events, Slash Commands, Interações (botões)
- Sem Lombok · Constructor injection · Records para VOs

---

## Pré-requisitos

- JDK 21+
- Maven 3.6+

---

## Quick start

1. **Compilar:** `mvn compile`
2. **Configurar Slack (local):** defina as variáveis de ambiente (ou use `application.yml`). Ex.: `export SLACK_BOT_TOKEN=xoxb-...` e `export APP_PUBLIC_BASE_URL=https://sua-url`. Ver [docs/CONFIG.md](docs/CONFIG.md).
3. **Rodar:** `mvn spring-boot:run` ou `./scripts/run-single-instance.sh`
4. **Testar envio:**  
   `curl -X POST http://localhost:8080/api/slack/channels/water-plants/messages -H "Content-Type: application/json" -d '{"text":"Hello!"}'`

**CRUD de atividades (UI)**  
- **Dev:** backend em 8080 + `cd frontend && npm run dev` (Vite em 5173). Acesse http://localhost:5173.  
- **Produção (tudo em 8080):** `./scripts/build-frontend.sh` depois `mvn spring-boot:run`. Acesse http://localhost:8080 (lista em Atividades, tipos em Tipos de atividade).

---

## Estrutura (alta nível)

```
src/main/java/com/smartzig/minion/
├── activity/           # Módulo Activity: launch, interaction resolver
├── config/             # Configurações (Slack, WebClient, Async, activities JSON)
├── controllers/        # REST (Slack inbound + API atividades e envio)
├── domain/             # Entidades e value objects (Activity, ChannelAndTs)
├── exceptions/         # Exceções e global handler
├── helpers/            # Montagem de blocos (ActivityBlocksHelper, AskBlocksHelper)
├── messaging/          # Módulo Messaging: gateway (api + impl)
├── persistence/        # JPA entities
├── repository/         # JPA repos + ActivityDefinitionSource
├── rest/               # SlackClient (HTTP)
├── scheduling/         # Expiração de launches
├── services/           # Services (notification, channel, launch, interaction, event)
└── vo/slack/           # Request/Response Slack
```

Arquitetura detalhada: [docs/ARCHITECTURE_MODULES.md](docs/ARCHITECTURE_MODULES.md).

---

## Deploy

- **Google Cloud Run (custo zero):** `export SLACK_BOT_TOKEN=xoxb-... && ./scripts/deploy-google-cloud-run.sh` — guia passo a passo: [docs/DEPLOY_GOOGLE_CLOUD_RUN.md](docs/DEPLOY_GOOGLE_CLOUD_RUN.md).
- **Outras plataformas:** imagem Docker `docker build -t smartzig-minion .`; variáveis `SLACK_BOT_TOKEN`, `APP_PUBLIC_BASE_URL`. Guia: [docs/DEPLOY.md](docs/DEPLOY.md) (Railway, Render, Fly.io, Cloud Run).

---

## Documentação

| Documento | Conteúdo |
|-----------|----------|
| [BASELINE.md](BASELINE.md) | Decisões técnicas e convenções de código |
| [docs/ARCHITECTURE_MODULES.md](docs/ARCHITECTURE_MODULES.md) | Módulos Messaging e Activity, fluxos, próximos passos |
| [docs/API_SLACK.md](docs/API_SLACK.md) | Contrato da API (paths, request/response) |
| [docs/CONFIG.md](docs/CONFIG.md) | Chaves de configuração |
| [docs/DEPLOY.md](docs/DEPLOY.md) | Deploy (Docker, Railway, Render, Fly.io, Cloud Run) |
| [docs/DEPLOY_GOOGLE_CLOUD_RUN.md](docs/DEPLOY_GOOGLE_CLOUD_RUN.md) | Deploy no Google Cloud Run (custo zero, passo a passo) |
| [docs/SECURITY.md](docs/SECURITY.md) | Credenciais e pre-commit |
| [docs/SLACK_SETUP.md](docs/SLACK_SETUP.md) | Configurar app Slack e interatividade |

---

## Testes

```bash
mvn test
```

Testes funcionais sobem a aplicação e validam endpoints (events, commands, send, interactions).
