# Arquitetura: dois módulos (Messaging + Activity)

Objetivo: **escalar sem mudar código** ao adicionar novos tipos de mensagem ou atividade. O módulo de **mensagens** só faz repasse, retry, erro e segurança; o módulo de **atividades** concentra cadastros, regras e resolução de respostas.

---

## Visão geral

```
                    ┌─────────────────────────────────────────────────────────┐
                    │                     CONTROLLERS / API                     │
                    │  (recebem HTTP: Slack webhooks, REST de atividades)     │
                    └───────────────────────────┬─────────────────────────────┘
                                                │
         ┌──────────────────────────────────────┼──────────────────────────────────────┐
         │                                      │                                        │
         ▼                                      ▼                                        ▼
┌─────────────────────┐            ┌─────────────────────┐            ┌─────────────────────┐
│   MÓDULO MESSAGING   │            │   MÓDULO ACTIVITY    │            │   Outros (events,    │
│   (Slack Gateway)   │◄───────────│   (atividades)       │            │   commands, etc.)    │
│                     │   envia     │                      │            │                     │
│ • Enviar mensagem   │   comando   │ • Definir atividades │            │                     │
│ • Atualizar msg     │             │ • Montar blocos      │            │                     │
│ • Receber interação │────────────►│ • Resolver resposta  │            │                     │
│ • Retry / erro      │  resolve    │   por action_id      │            │                     │
│ • Segurança (sign)  │  resposta  │ • Persistir launch   │            │                     │
└─────────────────────┘            └─────────────────────┘            └─────────────────────┘
         │                                      │
         ▼                                      ▼
   Slack API / Webhook              JSON, DB (definições)
```

---

## Módulo 1: Messaging (Slack Gateway)

**Responsabilidade única:** transporte de mensagens com e para o Slack. Nenhuma regra de negócio sobre “o que” é enviado ou “o que” responder.

### O que faz

- **Enviar mensagem:** recebe um comando genérico (canal, texto, blocos) e chama a API Slack (ou webhook). Retry em falha transitória.
- **Atualizar mensagem:** dado canal + `ts`, envia novo texto (ex.: “Pergunta substituída…”). Retry em falha.
- **Receber interação:** recebe o payload do Slack (block_actions), valida assinatura (segurança), extrai contexto (response_url, action_id, channel, user, message_ts). Chama um **resolver** (fornecido pelo módulo de atividades) para obter o texto da resposta. Envia esse texto para o `response_url` com retry.
- **Segurança:** validação do Slack signing secret nas requisições inbound.

### O que NÃO faz

- Não conhece atividades (water, meeting, etc.).
- Não monta blocos nem escolhe frases.
- Não persiste launch/answer; não acessa repositórios de atividade.
- Não decide “qual resposta mostrar” para um `action_id`; só executa o que o resolver devolver.

### Contratos (interfaces)

- **Outbound:** comando de envio = canal + texto (fallback) + blocos. Opcional: atualizar mensagem existente (canal + ts + novo texto).
- **Inbound (interação):** entrada = payload bruto; saída para o resolver = contexto (response_url, action_id, channel_id, message_ts, user_id). Resposta do resolver = texto a enviar + replace_original. O gateway só envia esse texto ao Slack.

Novos tipos de mensagem ou de atividade **não exigem alteração neste módulo**.

---

## Módulo 2: Activity (atividades e cadastros)

**Responsabilidade:** definir atividades, montar mensagens para cada tipo e resolver “o que responder” e efeitos colaterais (persistência) para cada interação.

### O que faz

- **Definições:** lê atividades de JSON (`src/main/resources/activities.json`) ou, no futuro, base. Cada atividade tem id, label, actionIdPrefix, respostas (yes/no/postpone), canal, ensureChannel, etc. Lançamentos são persistidos em `activity_launch` (channel_id, message_ts, status, task_id).
- **Montar mensagem:** dado um activityId e parâmetros, resolve canal (incluindo ensure channel), monta blocos (Block Kit) conforme o tipo da atividade (hoje só YES_NO_POSTPONE; no futuro outros tipos sem mudar o gateway). Produz o “comando de envio” que o gateway só executa.
- **Resolver interação:** dado o contexto (action_id, channel, message_ts, user_id):
  - identifica a atividade (por action_id prefix) e o botão (yes/no/postpone);
  - devolve o texto da resposta e indica replace_original;
  - opcionalmente persiste a resposta (quem clicou, qual resposta, etc.) e trata “expirar” anterior por taskId.
- **Orquestração de launch:** “lançar atividade” = montar mensagem + (opcional) expirar mensagem anterior por taskId (via gateway.updateMessage) + gateway.send + persistir launch (activity_launch). Tudo isso fica no módulo de atividade; o gateway só envia/atualiza.

### O que NÃO faz

- Não chama a API do Slack diretamente; usa apenas o gateway (send / updateMessage).
- Não implementa retry/erro de transporte nem validação de assinatura; isso fica no messaging.

### Escalabilidade sem mudar código

- **Novo tipo de atividade (ex.: nova pergunta com Sim/Não/Postergar):** novo registro em JSON (ou na base). Mesmo tipo de resposta (YES_NO_POSTPONE) → mesmo fluxo de blocos e resolução. Zero alteração no gateway e zero novo método no código.
- **Novo tipo de resposta (ex.: múltipla escolha):** novo valor em AnswerType + lógica no módulo de atividade para montar blocos e resolver action_id → texto. O gateway continua só “enviar o texto que o resolver devolver”.
- **Novos cadastros/canais:** config ou base; o módulo de atividade lê e monta o comando; o gateway só envia.

---

## Fluxos

### Envio (launch de atividade)

1. API/Controller recebe “lançar atividade X” (id, taskId, params).
2. **Módulo Activity:** resolve atividade por id, resolve canal (override ou ensure), monta blocos, (opcional) pede ao gateway “atualizar mensagem anterior” se taskId já existir.
3. **Módulo Messaging:** atualiza (se aplicável) e envia a mensagem (canal + texto + blocos). Retry em falha.
4. **Módulo Activity:** persiste o launch (activity_launch) com channel_id, message_ts, expires_at, etc.

### Interação (clique no botão)

1. Slack envia POST para nossa URL (payload block_actions).
2. **Módulo Messaging:** valida assinatura, parseia payload, extrai contexto (response_url, action_id, channel_id, message_ts, user_id). Chama **InteractionResponseResolver** (implementado pelo módulo Activity).
3. **Módulo Activity:** a partir do action_id, identifica atividade e botão; devolve texto da resposta; persiste recordAnswer (quem clicou, qual resposta).
4. **Módulo Messaging:** envia o texto para o response_url (replace_original). Retry em falha.

Em nenhum passo o gateway precisa saber “o que é water” ou “o que é meeting”; só executa envio e entrega o contexto ao resolver.

---

## Pacotes sugeridos (mesmo app)

- **`messaging`** (gateway): interfaces de envio e do resolver; implementação com SlackClient/WebClient; retry; validação de assinatura (quando implementada). Nenhum import de `activity` ou de domínio de atividade.
- **`messaging.api`** ou uso de DTOs: `SendMessageCommand`, `InteractionContext`, `InteractionResponse` (contratos entre gateway e activity).
- **`activity`** (já parcialmente existente): definições (Activity, AnswerType), fonte (JSON/DB), montagem de blocos, orquestração de launch, implementação de `InteractionResponseResolver` que usa ActivityDefinitionSource e ActivityLaunchService. Este módulo depende do módulo messaging (chama o gateway para enviar).

Controllers podem ficar em `controllers` e injetar o orquestrador de atividades e o gateway conforme o endpoint (Slack inbound → gateway; REST de atividades → orquestrador).

---

## Próximos passos (implementação incremental)

*(Itens 1–5 concluídos: interfaces, gateway, resolver, orquestrador de launch, remoção de launch/ask do SlackNotificationService.)*

1. **Definir interfaces no messaging:** `SlackMessageGateway` (send, updateMessage), `InteractionResponseResolver` (resolve(InteractionContext) → Optional<InteractionResponse>), DTOs.
2. **Implementar gateway:** classe que usa SlackClient/WebClient, chama o resolver em handleInteraction, aplica retry. Sem lógica de frase ou atividade.
3. **Implementar resolver no activity:** atual “phraseForAction” + recordAnswer movidos para uma classe que implementa `InteractionResponseResolver`.
4. **Orquestrador de launch:** em activity, “launch activity” = montar comando + (opcional) updateMessage + send + recordLaunch; controllers chamam o orquestrador, não mais sendAskWater/sendAskMeetingTomorrow diretamente.
5. **Deprecar/remover:** métodos específicos (sendAskWater, sendAskMeetingTomorrow, sendAsk) da interface de notificação; REST e webhooks passam a usar apenas “launch activity” ou “send message” genérico via gateway + activity.
6. **Segurança:** adicionar validação do Slack signing secret no gateway antes de processar payloads.
7. **Retry:** retry explícito no gateway em falhas transitórias (postMessage, response_url).

Com isso, novos casos = novos dados (JSON/DB) ou novos tipos em AnswerType + lógica em activity; o módulo de mensagens permanece estável.

---

## Contexto para evolução (pedidos de melhoria)

Resumo para manter coerência em futuras melhorias de código e arquitetura:

- **Dois módulos:** Messaging (só transporte, retry, erro, segurança) e Activity (definições, blocos, resolver, launch). Controllers orquestram; não colocar regras de negócio no gateway.
- **Escalabilidade sem mudar código:** novos tipos de mensagem/atividade = apenas config ou dados (JSON/DB); nenhuma alteração no módulo Messaging; no Activity, no máximo novo tipo em AnswerType + lógica de blocos/resolver.
- **Um log por processo:** cada fluxo (interação, launch/sendAsk) deve produzir exatamente um log ao final (sucesso ou erro). Evitar logs duplicados em controller, service e gateway.
- **Erros tratados e documentados:** exceções com código de negócio (ex.: ACTIVITY_NOT_FOUND, SLACK_SEND_FAILED); JavaDoc com @throws; contrato do gateway claro (send retorna Result sem lançar; handleInteraction não propaga exceção).
- **Convenções de código:** ver BASELINE.md (Records para VOs, constructor injection, sem Lombok, resposta de erro com code).

---

## Contexto para evolução (pedidos de melhoria)

- **Dois módulos:** Messaging = só transporte, retry, erro, segurança; Activity = definições, blocos, resolver resposta, launch. Não misturar responsabilidades.
- **Escalar sem mudar código:** novos tipos de mensagem/atividade = config ou dados (JSON/DB); zero alteração no gateway; lógica nova só no módulo Activity.
- **Um log por processo:** cada fluxo (interação, launch, sendAsk) gera exatamente um log ao final (sucesso ou erro). Evitar logs duplicados em controller/service/gateway.
- **Erros tratados e documentados:** exceções com código de negócio (ex.: ACTIVITY_NOT_FOUND, SLACK_SEND_FAILED); JavaDoc com @throws; contrato do gateway claro (send retorna Result, handleInteraction não propaga exceção).
- **Próximos passos técnicos:** validação Slack signing secret no gateway; retry explícito no gateway (postMessage, response_url).

---

## Contexto para evolução (pedidos de melhoria)

- **Dois módulos:** Messaging = só transporte, retry, erro, segurança; Activity = definições, blocos, resolver resposta, launch. Não misturar responsabilidades.
- **Escalar sem mudar código:** novos tipos de mensagem/atividade = config ou dados (JSON/DB); nenhuma alteração no gateway; lógica nova só no módulo Activity.
- **Um log por processo:** cada fluxo (interação, launch, sendAsk) deve produzir exatamente um log ao final (sucesso ou erro). Evitar logs duplicados em controller/service/gateway.
- **Erros tratados e documentados:** exceções com código de negócio; JavaDoc com `@throws` e códigos (ex.: ACTIVITY_NOT_FOUND, SLACK_SEND_FAILED). Gateway: `send()` não lança, retorna resultado; `handleInteraction` não propaga exceção.
- **Segurança:** validação do Slack signing secret no gateway (inbound) quando implementada.
