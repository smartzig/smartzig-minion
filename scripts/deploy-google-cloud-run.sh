#!/usr/bin/env bash
# Deploy do Smartzig Minion no Google Cloud Run (free tier).
# Uso: defina as variáveis abaixo (ou exporte no shell) e execute ./scripts/deploy-google-cloud-run.sh
# Na 1ª vez, deixe APP_PUBLIC_BASE_URL vazio; após o deploy, copie a URL do serviço e rode de novo com ela.
set -e
cd "$(dirname "$0")/.."

# --- Configure aqui (ou exporte antes de rodar) ---
REGION="${REGION:-us-central1}"
SERVICE_NAME="${SERVICE_NAME:-smartzig-minion}"
# Obrigatório: token do bot Slack (xoxb-...)
SLACK_BOT_TOKEN="${SLACK_BOT_TOKEN:-}"
# URL pública do serviço (após o 1º deploy, use a URL que o gcloud mostrar)
APP_PUBLIC_BASE_URL="${APP_PUBLIC_BASE_URL:-}"

if [ -z "$SLACK_BOT_TOKEN" ]; then
  echo "Erro: defina SLACK_BOT_TOKEN (ex.: export SLACK_BOT_TOKEN=xoxb-...)"
  exit 1
fi

echo "Deploy no Cloud Run: $SERVICE_NAME (região $REGION)"

ENV_VARS="SLACK_BOT_TOKEN=$SLACK_BOT_TOKEN"
if [ -n "$APP_PUBLIC_BASE_URL" ]; then
  ENV_VARS="$ENV_VARS,APP_PUBLIC_BASE_URL=$APP_PUBLIC_BASE_URL"
else
  echo "Dica: na 1ª vez APP_PUBLIC_BASE_URL pode ficar vazio. Após o deploy, atualize com a URL do serviço e rode este script de novo."
fi

gcloud run deploy "$SERVICE_NAME" \
  --source . \
  --region "$REGION" \
  --allow-unauthenticated \
  --memory 512Mi \
  --cpu 1 \
  --min-instances 0 \
  --max-instances 1 \
  --set-env-vars "$ENV_VARS"

echo ""
echo "Deploy concluído. URL do serviço:"
gcloud run services describe "$SERVICE_NAME" --region "$REGION" --format 'value(status.url)'
echo ""
echo "Configure no Slack (api.slack.com) as Request URLs usando a URL acima + /slack/events, /slack/commands, /slack/interactions"
echo "Guia completo: docs/DEPLOY_GOOGLE_CLOUD_RUN.md"
