#!/usr/bin/env sh
set -eu

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PROJECT_ROOT=$(dirname "$SCRIPT_DIR")
ENV_FILE="$PROJECT_ROOT/.env"
COMPOSE_FILE="$SCRIPT_DIR/docker-compose.yml"

if [ ! -f "$ENV_FILE" ]; then
    echo ".env was not found. Copy .env.example to .env and check its values." >&2
    exit 1
fi

if ! command -v docker >/dev/null 2>&1; then
    echo "Docker was not found. Install and start Docker." >&2
    exit 1
fi

docker compose version >/dev/null
docker compose \
    --project-directory "$PROJECT_ROOT" \
    --env-file "$ENV_FILE" \
    -f "$COMPOSE_FILE" \
    up -d --build --wait

echo "System started. Open the address configured by APP_PORT in .env."
