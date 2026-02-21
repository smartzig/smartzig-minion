#!/bin/sh
# Roda o Cloudflare Tunnel (minion-slack) para slack.smartzig.com -> localhost:8080
# Usa a configuração em .env (copie de .env.example e preencha CLOUDFLARED_TUNNEL_TOKEN).
# Em produção você não usa este script (app fica em servidor com URL pública).

set -e
cd "$(dirname "$0")/.."

if [ -f .env ]; then
  set -a
  . .env
  set +a
else
  echo "Dica: cp .env.example .env e preencha CLOUDFLARED_TUNNEL_TOKEN para usar este script."
fi

if [ -z "$CLOUDFLARED_TUNNEL_TOKEN" ] || [ "$CLOUDFLARED_TUNNEL_TOKEN" = "eyJhIjoiCOLE_SEU_TOKEN_AQUI" ]; then
  echo "ERRO: CLOUDFLARED_TUNNEL_TOKEN não definido ou ainda é o placeholder."
  echo "1. cp .env.example .env"
  echo "2. Edite .env e substitua CLOUDFLARED_TUNNEL_TOKEN pelo token real (Cloudflare Zero Trust -> Tunnels -> minion-slack -> Install connector -> macOS -> copie o valor após --token)"
  exit 1
fi

echo "Iniciando túnel (slack.smartzig.com -> localhost:8080). Deixe este terminal aberto."
exec cloudflared tunnel run --token "$CLOUDFLARED_TUNNEL_TOKEN"
