#!/bin/sh
# Garante que só uma instância do app rode: encerra qualquer processo na porta 8080 e sobe o Minion.
# Uso: ./scripts/run-single-instance.sh   ou   scripts/run-single-instance.sh

set -e
cd "$(dirname "$0")/.."

PORT=8080
if lsof -ti:"$PORT" >/dev/null 2>&1; then
  echo "Encerrando processo(s) na porta $PORT..."
  lsof -ti:"$PORT" | xargs kill -9 2>/dev/null || true
  sleep 1
fi

# Carrega .env se existir (ex.: APP_PUBLIC_BASE_URL=https://slack.smartzig.com)
if [ -f .env ]; then set -a; . .env; set +a; fi
echo "Iniciando uma única instância (porta $PORT). Defina SLACK_BOT_TOKEN e APP_PUBLIC_BASE_URL se necessário."
exec mvn spring-boot:run
