# Deploy — Smartzig Minion

Guia para colocar o Minion no ar (Railway, Render, Fly.io, Google Cloud Run, etc.) com **custo zero** ou baixo custo.

---

## Pré-requisitos

- Conta na plataforma escolhida (Railway, Render, Fly.io ou Google Cloud).
- App Slack configurado (token, Request URLs). Ver [SLACK_SETUP.md](SLACK_SETUP.md).
- Repositório no GitHub (recomendado para deploy automático).

---

## Build da imagem Docker

A imagem inclui **frontend (React)** e **backend (Spring Boot)** em um único JAR.

```bash
# Na raiz do repositório
docker build -t smartzig-minion:latest .
```

Teste local:

```bash
docker run --rm -p 8080:8080 \
  -e SLACK_BOT_TOKEN="xoxb-..." \
  -e APP_PUBLIC_BASE_URL="https://sua-url-publica.exemplo.com" \
  smartzig-minion:latest
```

Acesse `http://localhost:8080` (API + UI de atividades). Para o Slack receber eventos, a URL pública deve estar acessível (ngrok, tunnel ou domínio da plataforma).

---

## Variáveis de ambiente (produção)

Defina na plataforma (Railway, Render, Fly.io, Cloud Run):

| Variável | Obrigatória | Descrição |
|----------|-------------|-----------|
| `SLACK_BOT_TOKEN` | Sim | Bot User OAuth Token (`xoxb-...`). |
| `APP_PUBLIC_BASE_URL` | Sim | URL pública do app (ex.: `https://seu-app.railway.app`). Configure no Slack como base das Request URLs. |
| `PORT` | Não | Porta HTTP. A maioria das plataformas injeta automaticamente (8080, 3000, etc.). |
| `SLACK_ADMIN_EMAIL` | Opcional | E-mail do admin (ex.: para convite no canal de reunião). |
| `SLACK_MEETING_CHANNEL_NAME` | Opcional | Nome do canal meeting (default: `meeting-tomorrow`). |

Nenhum valor sensível no repositório; use sempre variáveis de ambiente ou secrets da plataforma.

---

## Onde fazer deploy

### Railway

1. Conecte o repositório GitHub ao Railway.
2. **New Project** → **Deploy from GitHub repo**.
3. Configure **Root Directory** = raiz do repo (onde está o `Dockerfile`).
4. **Variables:** adicione `SLACK_BOT_TOKEN`, `APP_PUBLIC_BASE_URL` (e opcionais).
5. Deploy: Railway detecta o Dockerfile e faz o build. A URL pública é algo como `https://smartzig-minion.up.railway.app`.
6. No Slack (api.slack.com), defina as Request URLs usando essa base:  
   `https://smartzig-minion.up.railway.app/slack/events`, `/slack/commands`, `/slack/interactions`.

### Render

1. **New** → **Web Service**.
2. Conecte o repositório; **Environment** = Docker.
3. **Environment Variables:** `SLACK_BOT_TOKEN`, `APP_PUBLIC_BASE_URL`.
4. Render usa `PORT` automaticamente. Após o deploy, use a URL do serviço no Slack.

### Fly.io

```bash
# Instale flyctl e faça login
fly auth login

# Na raiz do repo
fly launch   # escolha org, nome do app, região
# Adicione variáveis:
fly secrets set SLACK_BOT_TOKEN=xoxb-...
fly secrets set APP_PUBLIC_BASE_URL=https://seu-app.fly.dev
fly deploy
```

No Slack, use `https://seu-app.fly.dev` como base das Request URLs.

### Google Cloud Run (custo zero)

Deploy direto do código, com free tier (2M requisições/mês, scale to zero):

```bash
# Na raiz do repo (requer gcloud CLI e projeto com billing ativado)
export SLACK_BOT_TOKEN=xoxb-...
./scripts/deploy-google-cloud-run.sh
```

Na primeira vez, após o deploy, copie a URL do serviço e rode de novo com `APP_PUBLIC_BASE_URL=https://sua-url.run.app`.  
Guia completo (projeto, APIs, Slack): **[docs/DEPLOY_GOOGLE_CLOUD_RUN.md](DEPLOY_GOOGLE_CLOUD_RUN.md)**.

---

## Banco de dados

- **Padrão:** H2 em memória. Dados de atividades e launches são perdidos ao reiniciar o container. Ideal para teste e custo zero.
- **Persistência:** Para manter dados entre restarts:
  - **Opção A:** Volume persistente com H2 em arquivo (configurar `spring.datasource.url` para um path no volume).
  - **Opção B:** Postgres — adicione a dependência e `DATABASE_URL` (ou `SPRING_DATASOURCE_URL`); várias plataformas oferecem Postgres gerenciado (Railway, Render, Fly Postgres).

---

## Checklist pós-deploy

1. Health: `curl https://sua-url/actuator/health`
2. Request URLs no Slack apontando para a URL pública (events, commands, interactions).
3. Testar envio: `curl -X POST https://sua-url/api/slack/channels/SEU_CANAL/messages -H "Content-Type: application/json" -d '{"text":"Teste"}'`
4. UI: abra `https://sua-url/` e confira a lista de atividades.

---

## Referências

- [CONFIG.md](CONFIG.md) — Chaves de configuração e profiles.
- [SLACK_SETUP.md](SLACK_SETUP.md) — Configurar app Slack e Request URLs.
