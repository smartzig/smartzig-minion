# API Slack — Contrato para clientes

Endpoints com **canal e informações cruciais no path** para facilitar um client replicável em outros serviços.

**Base path:** `{baseUrl}/api/slack` (envio) e `{baseUrl}/slack` (inbound).

---

## Enviar mensagem

**POST** `/api/slack/channels/{channel}/messages`

- **channel** (path): nome ou ID do canal (ex: `water-plants`, `alerts`, `C0AFY2WE3T3`).
- **Body (JSON):**
  ```json
  {
    "text": "Texto da mensagem",
    "threadTs": "1771367603.471819"
  }
  ```
  - `text` (obrigatório): conteúdo da mensagem.
  - `threadTs` (opcional): timestamp do thread para responder.

- **200 OK** — mensagem enviada:
  ```json
  {
    "status": "sent",
    "channel": "water-plants",
    "ts": "1771367603.471819",
    "via": "api"
  }
  ```
  - `via`: `"api"` (bot token) ou `"webhook"`.

- **400** — body inválido (ex: `text` vazio). Resposta: `ErrorResponseVo` (`code`, `message`, `path`, `timestamp`).
- **503** — Slack não configurado (token ou webhook do canal). Resposta: `ErrorResponseVo` com `code: SLACK_NOT_CONFIGURED`.

**Exemplo (client):**
```http
POST /api/slack/channels/water-plants/messages
Content-Type: application/json

{"text":"Hello from client!"}
```

---

## Perguntar se regou a planta (ask-water)

**POST** `/api/slack/channels/{channel}/messages/ask-water`

Envia uma mensagem com a pergunta "Você regou a planta *{plantName}*?" e três botões: **Sim**, **Não**, **Postergar**. Requer bot token (Block Kit).

- **channel** (path): nome ou ID do canal.
- **Body (JSON):**
  ```json
  { "plantName": "Minha violeta", "taskId": "plant-violeta" }
  ```
  - `taskId` (opcional): identificador da tarefa. Se uma nova ask-water for enviada com o **mesmo taskId**, a mensagem anterior é expirada (atualizada no Slack para "Pergunta substituída por nova solicitação.") e a nova fica ativa. A tarefa expira apenas quando uma nova ação de mesmo id é registrada.

---

## Perguntar se marcou a reunião de amanhã (ask-meeting-tomorrow)

**POST** `/api/slack/messages/ask-meeting-tomorrow`

Garante o canal configurado em `slack.meeting-channel-name` (cria se não existir), adiciona o admin (`slack.admin-email`) como membro e envia a pergunta "Você marcou a reunião de amanhã?" com botões **Sim**, **Não**, **Postergar**. Requer bot token com scopes **channels:manage** e **users:read.email**.

- **Body (JSON):**
  ```json
  { "taskId": "meeting-1" }
  ```
  - `taskId` (opcional): mesmo comportamento que em ask-water (expira a mensagem anterior com o mesmo id).

- **200 OK** — mesma estrutura que ask-water (`status`, `channel`, `ts`, `via`).
- **503** — Slack não configurado.
- **502** — Token presente mas API falhou (ex.: escopos insuficientes).

- **200 OK** — mesma estrutura de `SendMessageResponseVo` (`status`, `channel`, `ts`, `via`).
- **503** — Slack não configurado (ask-water exige bot token).

Quando o usuário clica em um botão, o Slack envia a interação para **POST /slack/interactions**. O Minion reconhece o evento e substitui a mensagem pela frase do cenário:
- **Sim** → "Ótimo! Plantinha agradece."
- **Não** → "Tudo bem, não esqueça de regar depois!"
- **Postergar** → "Beleza, te lembro mais tarde."

### Como testar a resposta

1. **No Slack:** Envie a pergunta (ask-water), clique em Sim, Não ou Postergar. A mensagem deve ser substituída pela frase em até alguns segundos.
2. **Teste automatizado:** O projeto tem teste unitário que verifica o mapeamento action_id → frase (mock do WebClient) e teste funcional que envia um payload de interação e espera 202 Accepted.

### E se o usuário não clicar em 5 minutos?

**Nada acontece automaticamente.** A mensagem com os três botões permanece no canal; o Slack não remove nem expira os botões. O usuário pode clicar a qualquer momento (minutos ou horas depois).

Se no futuro quiser **lembrete** ou **expiração** (ex.: após 5 min atualizar para "Pergunta expirada" ou enviar um lembrete), será lógica de negócio adicional (job agendado ou similar).

---

## Receber eventos do Slack (inbound)

O Slack chama **nosso** servidor. Configure no app Slack a Request URL apontando para o Minion.

| Uso | Método e path | Quem chama |
|-----|----------------|------------|
| Eventos (event_callback, url_verification) | **POST** `/slack/events` | Slack |
| Slash commands | **POST** `/slack/commands` | Slack (form-urlencoded) |
| Interações (botões block_actions) | **POST** `/slack/interactions` | Slack (form field `payload` = JSON) |

- **Eventos:** body JSON. Para `type: url_verification`, responder com `{"challenge": "<valor>"}`. Para `type: event_callback`, processar `event`.
- **Commands:** form fields: `command`, `text`, `channel_id`, `user_id`, `response_url`, etc.
- **Interações:** form field `payload` contém JSON (type, response_url, actions). O Minion responde via `response_url` com a frase do cenário (water_yes, water_no, water_postpone).

Um client em outro serviço que **envia** mensagens usa apenas:
`POST {minionBaseUrl}/api/slack/channels/{channel}/messages`.

---

## Resumo para client replicável

| Ação | Endpoint | Observação |
|------|----------|------------|
| Enviar mensagem | `POST /api/slack/channels/{channel}/messages` | Body: `{"text":"...", "threadTs": "..."}` (threadTs opcional) |
| Pergunta rega (botões) | `POST /api/slack/channels/{channel}/messages/ask-water` | Body: `{"plantName":"..."}` |
| Receber eventos | Slack → `POST /slack/events` | Configurar Request URL no Slack |
| Receber comandos | Slack → `POST /slack/commands` | Configurar Request URL no Slack |
| Receber interações (botões) | Slack → `POST /slack/interactions` | Configurar Interactivity Request URL no Slack |

**URL de envio para o client:**  
`{baseUrl}/api/slack/channels/{channel}/messages`  
Ex.: `https://minion.example.com/api/slack/channels/water-plants/messages`
