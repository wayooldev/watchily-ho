#!/usr/bin/env bash
set -euo pipefail

# Reads watchily password from existing VPS secrets file; does not echo it.
PASSWORDS_FILE="${PASSWORDS_FILE:-/root/postgres/app-passwords.env}"
if [[ ! -f "$PASSWORDS_FILE" ]]; then
  echo "missing $PASSWORDS_FILE" >&2
  exit 1
fi

# shellcheck disable=SC1090
source "$PASSWORDS_FILE"

if [[ -z "${WATCHILY_DB_PASSWORD:-}" && -z "${watchily_password:-}" && -z "${WATCHILY_PASSWORD:-}" ]]; then
  echo "watchily password var not found in $PASSWORDS_FILE; dumping keys only:" >&2
  grep -E '^[A-Za-z0-9_]+=' "$PASSWORDS_FILE" | cut -d= -f1 >&2
  exit 1
fi

PW="${WATCHILY_DB_PASSWORD:-${WATCHILY_PASSWORD:-${watchily_PASSWORD}}}"

umask 077
cat > /opt/watchily/.env <<EOF
ADDR=:8080
APP_ENV=production
DATABASE_URL=postgres://watchily:${PW}@shared-postgres:5432/watchily?sslmode=require
REDIS_URL=redis://watchily-redis:6379/0
CORS_ORIGINS=https://watchily.wayool.com,http://localhost:5173
EOF

docker exec -e PGPASSWORD="$PW" shared-postgres \
  psql -U watchily -d watchily -c 'SELECT count(*) AS profiles FROM profiles;'

echo "wrote /opt/watchily/.env"
