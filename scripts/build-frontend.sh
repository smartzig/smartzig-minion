#!/usr/bin/env bash
# Builda o frontend e copia dist para src/main/resources/static (servido pelo Spring Boot).
set -e
cd "$(dirname "$0")/.."
echo "Building frontend..."
cd frontend && npm run build && cd ..
echo "Copying frontend/dist to src/main/resources/static..."
rm -rf src/main/resources/static
mkdir -p src/main/resources/static
cp -r frontend/dist/* src/main/resources/static/
echo "Done. Run the app and open http://localhost:8080"
