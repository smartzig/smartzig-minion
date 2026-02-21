# Configuração Slack

Guia para conectar o projeto a um app Slack (envio e, opcionalmente, recepção de eventos/comandos). Lista completa de chaves: [CONFIG.md](CONFIG.md).

Para expor a app em local (túnel) ou em produção (DNS/subdomínio), use ngrok, Cloudflare Tunnel ou o procedimento da sua infraestrutura; a Request URL no Slack deve ser a URL pública + `/slack/interactions` (e `/slack/events`, `/slack/commands` se usar).

---

## 1. No Slack (api.slack.com)

### Criar ou usar um app

1. Acesse [Slack API — Your Apps](https://api.slack.com/apps) e crie um app (**From scratch** / **Do zero**) ou abra um existente.
2. Vá em **OAuth e permissões** (menu lateral esquerdo; em inglês: *OAuth & Permissions*).
3. Na seção **Permissões de escopo** (ou **Scopes**), localize **Permissões do token do bot** (*Bot Token Scopes*). Clique em **Adicionar escopo OAuth** (*Add an OAuth Scope*) e adicione:
   - **`chat:write`** — para enviar mensagens (obrigatório).
   - Para o fluxo "reunião amanhã" (criar canal e adicionar admin), adicione também:
     - **`channels:manage`** — criar canal e convidar usuários
     - **`channels:read`** — listar canais (quando o nome já existe)
     - **`users:read.email`** — buscar usuário por e-mail (ex.: seu-email@exemplo.com)
   - Para listar usuários (GET /api/slack/users, teste para ver e-mails): **`users:read`**
4. No topo da mesma página **OAuth e permissões**, clique em **Instalar no workspace** (ou **Reinstalar** / *Install to Workspace*). Autorize e copie o **Token de OAuth do bot** (*Bot User OAuth Token*, começa com `xoxb-...`).
5. No canal onde o bot vai enviar (ex.: `#water-plants`), convide o bot: **`/invite @NomeDoBot`**.

**Para o fluxo "reunião amanhã":** o bot cria o canal e tenta convidar o admin. Em **application-local.yml** defina **`slack.admin-email`** com o e-mail do usuário no Slack (ex.: `seu-email@exemplo.com`). Esse e-mail deve ser o da conta do workspace. Se o Slack retornar **users_not_found** no convite (canal é criado, mas o convite falha), é uma limitação conhecida em alguns workspaces (ex.: conta em estado “removido”, políticas do workspace ou plano). Nesse caso, entre no canal **#meeting-tomorrow** manualmente (procure o canal no Slack e clique em “Entrar”) ou peça a um admin para te adicionar.

### Botões Sim/Não/Postergar (obrigatório para ask-water)

Se você clica nos botões e **nada acontece** (ou *"Este app não está configurado para realizar respostas interativas"*), a causa mais comum é a **Request URL de Interatividade** no Slack apontar para outro lugar que não o servidor que está no ar.

- **Deploy no Cloud Run:** em [api.slack.com](https://api.slack.com/apps) → seu app → **Interactivity & Shortcuts** → **Request URL** deve ser **exatamente** a URL do serviço + `/slack/interactions`, por exemplo:  
  `https://smartzig-minion-XXXXX-uc.a.run.app/slack/interactions`  
  (pegue a URL no final do `./scripts/deploy-google-cloud-run.sh` ou com `gcloud run services describe smartzig-minion --region us-central1 --format 'value(status.url)'`).  
  Se a Request URL estiver como `https://slack.smarzig.com/slack/interactions` (ou outro domínio), o Slack envia o clique **para esse host**. Só funciona se esse domínio estiver apontando para o mesmo app (ex.: Cloud Run). Caso contrário, altere para a URL do Cloud Run e salve.

1. **Em local:** use um túnel para o Slack alcançar seu app, por exemplo:
   ```bash
   ngrok http 8080
   ```
   Anote a URL pública (ex.: `https://abc123.ngrok.io`).

2. Guarde a URL do túnel em **properties**: em `application-local.yml` defina `app.public-base-url` (ex.: `https://abc123.ngrok-free.app`). Ao subir a app, o **log** mostra as Request URLs completas para copiar e colar no Slack. Quando a URL mudar (ex.: novo ngrok), altere só essa property e reinicie; o log mostra a nova URL.
3. No [Slack API — Your Apps](https://api.slack.com/apps) → seu app → **Interactivity & Shortcuts**.
4. Ative **Interactivity** (On).
5. Em **Request URL** coloque a URL de Interactivity que apareceu no log (ex.: `https://abc123.ngrok-free.app/slack/interactions`).
6. Salve (**Save Changes**).

Depois disso, ao clicar em Sim/Não/Postergar o Slack envia o payload para o Minion e a mensagem é substituída pela resposta.

**Checklist para os botões funcionarem (subdomínio slack.smarzig.com):**

1. **application-local.yml** existe (copie de `application-local.yml.example`) e contém:
   - `app.public-base-url: "https://slack.smarzig.com"`
   - `slack.api.bot-token: "xoxb-..."`
2. **Slack (api.slack.com)** → seu app → **Interactivity & Shortcuts** → **Request URL** = exatamente **`https://slack.smarzig.com/slack/interactions`** → **Save**.
3. **Túnel** rodando (`./scripts/run-tunnel.sh` ou `cloudflared tunnel run --token ...`).
4. **App** rodando (`./scripts/run-single-instance.sh`).
5. Ao subir a app, o log deve mostrar as URLs (se `app.public-base-url` estiver definido). Ao clicar no botão, o log deve mostrar `Interaction handled: action_id=..., outcome=sent` (ou mensagem de erro).

**Aviso "O Slack não trata de cargas" ao clicar no botão?** O Slack não recebeu 200 OK da sua app a tempo. Confira: Request URL = `https://slack.smarzig.com/slack/interactions`, túnel e app rodando; teste no Mac: `curl -i https://slack.smarzig.com/slack/interactions` → 405.

**Clique no botão mas nada aparece no log?** O Slack não está conseguindo chamar sua app. Confira:
- **Slack (api.slack.com)** → seu app → **Interactivity & Shortcuts** → **Request URL** deve ser exatamente **`https://slack.smarzig.com/slack/interactions`** (ou sua URL pública + `/slack/interactions`) → **Save**.
- Túnel rodando (`./scripts/run-tunnel.sh`) e app rodando.
- Teste se a URL está acessível **no seu Mac** (túnel e app rodando): `curl -i https://slack.smarzig.com/slack/interactions` → deve retornar **405 Method Not Allowed**. Se der "Could not resolve host", o DNS de slack.smarzig.com aí ainda não está na Cloudflare; se der timeout, o túnel não está conectado.

**"Tunnel server stopped" / túnel caiu?** O túnel precisa ficar rodando para o Slack alcançar sua app. Suba de novo e deixe o terminal aberto:
  ```bash
  # Token no .env ou: export CLOUDFLARED_TUNNEL_TOKEN="eyJhIjoi..."
  ./scripts/run-tunnel.sh
  ```
  Enquanto o túnel estiver parado, `curl https://slack.smarzig.com/...` pode falhar com "Could not resolve host" ou timeout, e os cliques nos botões não chegam na app.

**"Could not resolve host: slack.smarzig.com"?** O seu Mac não está resolvendo o nome. Confira: (1) **Cloudflare** → túnel **minion-slack** → aba **Public Hostname** → existe **slack** em **smarzig.com** apontando para `localhost:8080`? (a Cloudflare cria o DNS ao salvar); (2) **GoDaddy** → smarzig.com está com os **nameservers** da Cloudflare? Se tudo estiver certo, aguarde alguns minutos de propagação e teste de novo.

### Opcional — outros eventos

- **Event Subscriptions** → Enable → Request URL: `https://SEU_DOMINIO/slack/events`.
- **Slash Commands** → Request URL: `https://SEU_DOMINIO/slack/commands`.

---

## 2. No projeto

1. Copie o example e preencha o token:
   ```bash
   cp src/main/resources/application-local.yml.example src/main/resources/application-local.yml
   ```
2. Edite `application-local.yml` (veja o example para todos os campos):
   ```yaml
   app:
     public-base-url: "https://seu-subdominio.ngrok-free.app"   # URL do túnel; use em Slack Interactivity
   slack:
     api:
       bot-token: "xoxb-seu-token-aqui"
     webhooks: {}
   ```
   Esse arquivo **não é commitado** (ver [SECURITY.md](SECURITY.md)).

3. Rode com profile `local` (carrega `application-local.yml`) e teste:
   ```bash
   SPRING_PROFILES_ACTIVE=local mvn spring-boot:run
   # ou: ./scripts/run-single-instance.sh
   curl -X POST http://localhost:8080/api/slack/channels/water-plants/messages \
     -H "Content-Type: application/json" \
     -d '{"text":"Hello from Minion!"}'
   ```
   O canal fica no path (`water-plants`); troque pelo nome do seu canal.

---

## Endpoints

| Uso | Endpoint | Observação |
|-----|----------|------------|
| Enviar mensagem | `POST /api/slack/channels/{channel}/messages` | Canal no path; body: `{"text":"...", "threadTs":"..."}` (threadTs opcional) |
| Eventos do Slack | `POST /slack/events` | URL verification + event_callback |
| Slash commands | `POST /slack/commands` | form-urlencoded |

Contrato completo para clientes replicáveis: [API_SLACK.md](API_SLACK.md).

---

## Erros comuns

- **"Este app não está configurado para realizar respostas interativas"** — Configure a URL em **Interactivity & Shortcuts** → Request URL = `https://SEU_TUNEL/slack/interactions`. Em local use ngrok (veja seção dos botões acima).
- **502 / Not configured** — Token ausente ou profile `local` não ativo; use `SPRING_PROFILES_ACTIVE=local` e confira `application-local.yml`.
- **channel_not_found** — Bot não está no canal; use `/invite @SeuBot` no canal.
- **unauthorized** — Token inválido ou scope `chat:write` faltando.
