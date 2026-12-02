#!/usr/bin/env bash
set -euo pipefail
cd /opt/watchily
cp docker-compose.vps.yml docker-compose.yml
docker stop watchily-api watchily-redis 2>/dev/null || true
docker rm watchily-api watchily-redis 2>/dev/null || true
docker compose up -d
sleep 8
docker ps --format '{{.Names}} {{.Status}}' | grep watchily || true
echo 'NETWORKS:'
docker inspect watchily-api --format '{{range $k,$v := .NetworkSettings.Networks}}{{$k}} {{$v.IPAddress}}; {{end}}'
curl -sS -o /dev/null -w 'health=%{http_code}\n' https://api.watchily.wayool.com/healthz
curl -sS -o /dev/null -w 'lists=%{http_code}\n' https://api.watchily.wayool.com/api/lists
curl -sS -o /dev/null -w 'pair=%{http_code}\n' -X POST https://api.watchily.wayool.com/api/auth/pair/start -H 'content-type: application/json' -d '{}'
docker logs watchily-api --tail 20 2>&1 || true
