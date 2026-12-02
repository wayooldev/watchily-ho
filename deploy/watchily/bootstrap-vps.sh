#!/usr/bin/env bash
set -euo pipefail
mkdir -p /opt/watchily
cd /opt/watchily

# Dedicated Redis if missing
if ! docker ps -a --format '{{.Names}}' | grep -qx watchily-redis; then
  docker run -d --name watchily-redis --restart unless-stopped \
    -p 127.0.0.1:6390:6379 redis:7-alpine
fi
docker start watchily-redis >/dev/null || true

# Smoke redis
docker exec watchily-redis redis-cli ping

# Apply migrations onto existing watchily DB (idempotent IF NOT EXISTS)
if [[ -f /opt/watchily/migrations/000001_init.up.sql ]]; then
  docker exec -i shared-postgres psql -U watchily -d watchily < /opt/watchily/migrations/000001_init.up.sql
fi

echo "bootstrap ok"
