# Configuração do Minion

Todas as configurações em **um único** `application.yml`. Sem profiles. Valores sensíveis e por ambiente vêm de **variáveis de ambiente** (local ou deploy).

---

## Onde cada coisa fica

| Onde | Uso |
|------|-----|
| **application.yml** (commitado) | Todas as chaves com placeholders `${VAR:default}`. Sem tokens nem URLs reais no repo. |
| **Variáveis de ambiente** | Local: `export SLACK_BOT_TOKEN=xoxb-... APP_PUBLIC_BASE_URL=https://...`. Deploy: definir na plataforma (Cloud Run, etc.). |

---

## Chaves de configuração

### app

| Chave | application.yml | application-local / env | Descrição |
|-------|-----------------|--------------------------|-----------|
| `app.public-base-url` | `${APP_PUBLIC_BASE_URL:}` | env | URL pública do app. O log mostra as Request URLs para colar no Slack quando definido. |
| `app.slack-events-path` | (default `/slack/events`) | opcional | Path para Event Subscriptions. Request URL = public-base-url + path. Usado por SlackUrlsStartupLogger. |
| `app.slack-commands-path` | (default `/slack/commands`) | opcional | Path para Slash Commands. Usado por SlackUrlsStartupLogger. |
| `app.slack-interactions-path` | (default `/slack/interactions`) | opcional | Path para Interactivity (botões). Usado por SlackUrlsStartupLogger. |
| `app.activity-expiration-interval-ms` | `${ACTIVITY_EXPIRATION_INTERVAL_MS:60000}` | opcional | Intervalo (ms) entre execuções do job que marca launches expirados. Usado por ActivityExpirationScheduler. |

### slack

| Chave | application.yml | application-local / env | Descrição |
|-------|-----------------|--------------------------|-----------|
| `slack.api.base-url` | `${SLACK_API_BASE_URL:https://slack.com/api}` | opcional | Base da API Slack. |
| `slack.api.bot-token` | `${SLACK_BOT_TOKEN:}` | env | Bot User OAuth Token (`xoxb-...`). Obrigatório para envio e fluxos com botões. |
| `slack.webhooks` | `{}` | opcional | Map canal → URL de webhook (opcional). |
| `slack.default-channel` | `${SLACK_DEFAULT_CHANNEL:}` | opcional | Canal padrão (reservado para uso futuro). |
| `slack.admin-email` | `${SLACK_ADMIN_EMAIL:}` | env | E-mail do admin (canal de meeting). Usado por ask-meeting-tomorrow. |
| `slack.meeting-channel-name` | `${SLACK_MEETING_CHANNEL_NAME:meeting-tomorrow}` | opcional | Nome do canal para o fluxo "reunião amanhã". |
| `slack.ask-flows` | (default water + meeting_tomorrow) | opcional | Fluxos de pergunta com botões Sim/Não/Postergar. Cada fluxo: `question-template`, `response-yes`, `response-no`, `response-postpone`, `action-id-prefix`. |

### server

| Chave | application.yml | application-local / env | Descrição |
|-------|-----------------|--------------------------|-----------|
| `server.port` | `${SERVER_PORT:8080}` | env em deploy | Porta HTTP. |

---

## Links para o bot (Slack)

Com `app.public-base-url` definido (ex.: `https://abc123.ngrok-free.app`), configurar no app Slack (api.slack.com) as Request URLs:

- **Event Subscriptions:** `{app.public-base-url}/slack/events`
- **Slash Commands:** `{app.public-base-url}/slack/commands`
- **Interactivity & Shortcuts (botões):** `{app.public-base-url}/slack/interactions`

Nenhum link fica hardcoded no repositório; tudo derivado da URL base.

---

## Variáveis de ambiente (local e deploy)

**Local — no terminal antes de rodar o app:**
```bash
export SLACK_BOT_TOKEN=xoxb-...
export APP_PUBLIC_BASE_URL=https://sua-url   # ngrok ou URL do deploy
# opcionais: SLACK_ADMIN_EMAIL, SLACK_MEETING_CHANNEL_NAME
mvn spring-boot:run
```

**Deploy:** defina as mesmas variáveis na plataforma (Cloud Run, Railway, etc.). Nenhum valor sensível no repositório.

---

## Referência (vault / produção)

**Boas práticas para testar local vs prod da mesma forma:**

1. **O app sempre lê config por propriedades/env** — não importa se o valor veio de `application-local.yml`, de env ou do vault. Em produção você só troca a **fonte** dos valores, não o código.
2. **Local:** use profile `local` + `application-local.yml` (gitignored). Rápido, sem infra.
3. **Produção:** use um **vault** (ou secrets manager) para guardar segredos e injetar como variáveis de ambiente no processo (ou via Spring Cloud Vault). Assim você não deixa token/URL em yml commitado nem em env vars estáticas no servidor.

**Opções de vault em produção:**

| Ferramenta | Uso típico |
|------------|------------|
| **HashiCorp Vault** | On-prem ou cloud; integração via [Spring Cloud Vault](https://spring.io/projects/spring-cloud-vault) ou injeção de env pelo runtime (Kubernetes, etc.). |
| **AWS Secrets Manager** | App na AWS; variáveis injetadas no task/container ou lidas no startup. |
| **Azure Key Vault** | Idem para Azure. |
| **Kubernetes Secrets** | Env vars ou arquivos montados no pod; o “vault” é o cluster. |

**Garantir paridade local/prod:**

- Mesmas chaves de config em todos os ambientes (ex.: `SLACK_BOT_TOKEN`, `APP_PUBLIC_BASE_URL`). Em local vêm do yml; em prod vêm do vault (mapeados para env com os mesmos nomes).
- Em prod: definir `SPRING_PROFILES_ACTIVE=production` (ou omitir para default) e **nunca** montar `application-local.yml`.
- Testar em staging com os mesmos nomes de env que em produção, valores de teste.

**Uso:** defina `SLACK_BOT_TOKEN` e `APP_PUBLIC_BASE_URL` (local ou na plataforma de deploy). Ver exemplos acima.
