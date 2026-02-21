# Deploy no Google Cloud Run (custo zero)

Este guia configura o Smartzig Minion no **Google Cloud Run** usando o **free tier**, para que o custo mensal seja **zero** enquanto o uso ficar dentro dos limites gratuitos.

---

## Por que Cloud Run e custo zero?

- **Scale to zero:** quando ninguém acessa, a instância desliga e você não paga.
- **Free tier mensal (sempre gratuito):**
  - 2 milhões de requisições/mês  
  - 180.000 vCPU-segundos/mês  
  - 360.000 GiB-segundos de memória/mês  
- Regiões que contam para o free tier: por exemplo **us-central1**, **us-east1** (e outras Tier 1).  
- Um app pequeno (Slack bot + UI) costuma ficar dentro desse limite e **não gera cobrança**.

**Importante:** é necessário ter uma conta Google Cloud e um projeto com faturamento ativado (pode usar os **US$ 300 de créditos gratuitos** para novos usuários; após isso, o uso dentro do free tier continua sem custo).

---

## Pré-requisitos

1. **Conta Google** e acesso ao [Google Cloud Console](https://console.cloud.google.com).
2. **gcloud CLI** instalado: [Instalar Google Cloud CLI](https://cloud.google.com/sdk/docs/install).
3. **App Slack** configurado (token, Request URLs). Ver [SLACK_SETUP.md](SLACK_SETUP.md).
4. Variáveis que você vai precisar:
   - `SLACK_BOT_TOKEN` (Bot User OAuth Token, `xoxb-...`)
   - `APP_PUBLIC_BASE_URL` (será a URL do Cloud Run, você define depois do primeiro deploy)

---

## Passo 1: Login e projeto

```bash
# Login no Google Cloud
gcloud auth login

# Criar projeto (ou use um existente)
gcloud projects create smartzig-minion --name="Smartzig Minion"

# Definir projeto padrão
gcloud config set project smartzig-minion
```

Se o projeto já existir:

```bash
gcloud config set project SEU_PROJECT_ID
```

---

## Passo 2: Ativar APIs e faturamento

1. **Faturamento:** no Console, vá em **Billing** e associe uma conta de faturamento ao projeto (necessário para Cloud Run; os créditos gratuitos ou o free tier evitam cobrança dentro dos limites).
2. **APIs:** ative a API do Cloud Run e do Cloud Build:

```bash
gcloud services enable run.googleapis.com
gcloud services enable cloudbuild.googleapis.com
```

---

## Passo 3: Deploy a partir do código (recomendado)

Na **raiz do repositório** (onde está o `Dockerfile`):

```bash
# Região que entra no free tier (ex.: us-central1)
export REGION=us-central1

gcloud run deploy smartzig-minion \
  --source . \
  --region $REGION \
  --allow-unauthenticated \
  --memory 512Mi \
  --cpu 1 \
  --min-instances 0 \
  --max-instances 1 \
  --set-env-vars "SLACK_BOT_TOKEN=xoxb-SEU_TOKEN,APP_PUBLIC_BASE_URL=https://smartzig-minion-XXXXX-uc.a.run.app"
```

**Atenção:** na primeira vez, `APP_PUBLIC_BASE_URL` ainda não existe. Faça assim:

1. Rode o comando **sem** `APP_PUBLIC_BASE_URL` (só com `SLACK_BOT_TOKEN`):
   ```bash
   gcloud run deploy smartzig-minion \
     --source . \
     --region us-central1 \
     --allow-unauthenticated \
     --memory 512Mi \
     --cpu 1 \
     --min-instances 0 \
     --max-instances 1 \
     --set-env-vars "SLACK_BOT_TOKEN=xoxb-SEU_TOKEN"
   ```
2. No final do deploy, o gcloud mostra a URL do serviço, por exemplo:  
   `https://smartzig-minion-xxxxx-uc.a.run.app`
3. Atualize o serviço com a URL correta:
   ```bash
   gcloud run services update smartzig-minion \
     --region us-central1 \
     --update-env-vars "APP_PUBLIC_BASE_URL=https://smartzig-minion-XXXXX-uc.a.run.app"
   ```
   (substitua pela URL que apareceu no passo 2.)

**Ou use o script** (veja abaixo), que pode ser ajustado para ler a URL após o primeiro deploy.

---

## Passo 4: Usar o script de deploy (opcional)

Há um script que centraliza o deploy e as variáveis:

```bash
# Edite o script e defina SLACK_BOT_TOKEN e (após o 1º deploy) APP_PUBLIC_BASE_URL
./scripts/deploy-google-cloud-run.sh
```

Na primeira execução, você pode deixar `APP_PUBLIC_BASE_URL` vazio no script; depois do deploy, copie a URL do serviço, coloque no script e rode de novo para atualizar a variável.

---

## Passo 5: Configurar o Slack

Com a URL do Cloud Run (ex.: `https://smartzig-minion-xxxxx-uc.a.run.app`), no [Slack API](https://api.slack.com/apps) → seu app → **Event Subscriptions**, **Slash Commands**, **Interactivity**:

- **Event Subscriptions — Request URL:** `https://smartzig-minion-xxxxx-uc.a.run.app/slack/events`
- **Slash Commands — URL:** `https://smartzig-minion-xxxxx-uc.a.run.app/slack/commands`
- **Interactivity — Request URL:** `https://smartzig-minion-xxxxx-uc.a.run.app/slack/interactions`

Salve e reinicie o app no workspace se necessário.

---

## Manter no free tier

- **memória:** 512 MiB é suficiente para o Minion e ajuda a ficar dentro dos GiB-segundos gratuitos.
- **CPU:** 1 vCPU.
- **min-instances 0:** scale to zero quando não há tráfego (não paga quando parado).
- **max-instances 1:** limita picos e custo em caso de tráfego alto.

Se quiser ainda mais economia e o app for muito leve, pode testar com `--memory 256Mi` (ajuste só se notar falta de memória).

---

## Comandos úteis

```bash
# Ver URL do serviço
gcloud run services describe smartzig-minion --region us-central1 --format 'value(status.url)'

# Ver logs (últimas entradas)
gcloud run services logs read smartzig-minion --region us-central1

# Atualizar só variáveis de ambiente
gcloud run services update smartzig-minion --region us-central1 \
  --update-env-vars "SLACK_BOT_TOKEN=xoxb-novo,APP_PUBLIC_BASE_URL=https://sua-url"
```

---

## Ver logs ao vivo (streaming)

**No terminal (gcloud):**

```bash
gcloud beta run services logs tail smartzig-minion --region us-central1
```

Os logs do serviço aparecem em tempo real. Para sair: `Ctrl+C`.

**No Console (navegador):**

1. Abra [Cloud Run](https://console.cloud.google.com/run).
2. Clique no serviço **smartzig-minion**.
3. Aba **Logs** — as entradas vão aparecendo; você pode usar o botão **Stream logs** (ou **Atualizar**) para acompanhar ao vivo.

Alternativa: [Logs Explorer](https://console.cloud.google.com/logs) → use o filtro por recurso **Cloud Run** / revisão do serviço **smartzig-minion** e ative **Stream logs**.

---

## Checklist

- [ ] `gcloud auth login` e projeto configurado  
- [ ] APIs Cloud Run e Cloud Build ativadas  
- [ ] Deploy com `gcloud run deploy --source .` (ou script)  
- [ ] Variáveis `SLACK_BOT_TOKEN` e `APP_PUBLIC_BASE_URL` definidas  
- [ ] Request URLs do Slack apontando para a URL do Cloud Run  
- [ ] Teste: `curl https://sua-url/actuator/health` e abertura da UI em `https://sua-url/`

---

## Referências

- [Cloud Run — Free tier](https://cloud.google.com/run/pricing#free-tier)
- [Deploy from source (gcloud run deploy --source)](https://cloud.google.com/run/docs/deploying-source-code)
- [SLACK_SETUP.md](SLACK_SETUP.md) — Configurar app Slack
