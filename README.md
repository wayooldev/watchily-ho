## ¿Qué es Bingely?

Bingely es una aplicación web tipo JustWatch que te ayuda a descubrir en qué plataformas de streaming están disponibles películas y series en tu región.

**En vivo:** https://watchily.wayool.com/

## ¿Para quién es?

Para personas que quieren saber rápidamente dónde ver un título (Netflix, Disney+, Prime Video, etc.) sin buscar manualmente en cada servicio, y que quieren personalizar resultados según sus suscripciones.

## FAQ

### ¿Cómo sé dónde ver una película o serie?

Busca el título en Bingely o abre su ficha de detalle. Bingely muestra en qué plataformas está disponible para ver con suscripción, alquiler o compra en tu región.

### ¿Necesito pagar para usar Bingely?

No. Bingely es gratuito. Solo necesitas crear una cuenta si quieres guardar listas y filtrar por tus plataformas suscritas.

### ¿De dónde obtiene Bingely la información de streaming?

Bingely combina datos de Watchmode y Streaming Availability para mostrar disponibilidad actualizada por país y plataforma.

# Watchily

App tipo JustWatch: descubre dónde ver películas y series en streaming.

- **Web**: Vite + Bun 1.5.0 + React + Tailwind (`apps/web`) en Vercel
- **API**: Go en Hetzner (`apps/api`) en `https://api.watchily.wayool.com`
- **Auth**: Clerk (Bearer JWT + webhook)
- **DB / jobs**: Postgres + Redis en VPS (`deploy/watchily/`)
- **Streaming data**: Watchmode + Streaming Availability / movieofthenight

Auth/clientes: [`docs/auth-and-clients.md`](docs/auth-and-clients.md). Cutover: `openspec/changes/migrate-next-to-go-vite`.

## Setup local

Igual que Passward / TravelPanda: dos terminales desde la raíz del repo.

```bash
bun install   # Bun 1.5.0; workspaces raíz + apps/web (un solo bun.lock)
cp apps/web/.env.local.example apps/web/.env.local   # VITE_CLERK_*
cp apps/api/.env.example apps/api/.env               # DATABASE_URL=…@db.wayool.com… + Clerk
```

```bash
bun run dev:api    # Go → Postgres VPS (db.wayool.com); http://127.0.0.1:8080
bun run dev        # Vite; proxy /api → :8080; http://127.0.0.1:5173
```

`apps/api` carga `apps/api/.env` solo (como Passward). En VPS usa `shared-postgres`; en local `db.wayool.com:5432`. `REDIS_URL` vacío = sin Redis.

Nunca pongas `DATABASE_URL`, `CLERK_SECRET_KEY` ni webhook secrets en Vercel frontend. Solo `VITE_*` publishable.

## Deploy

1. **Vercel** proyecto `watchily-ho`, Root Directory `apps/web`, install `bash scripts/vercel-bun.sh install --frozen-lockfile`, build `bash ../../scripts/vercel-bun.sh run build` (`bun check && vite build`), output `dist`. The helper runs Bun 1.5.0, installing that release from bun.sh when the container Bun is a different version.
2. Rewrite `/api/*` → `https://api.watchily.wayool.com/api/*`.
3. **VPS** `/opt/watchily`: compose (`watchily-api` + `watchily-redis` en red `postgres_default`) + certbot/nginx.
4. Clerk: allowed origins + redirect URLs + webhook `https://api.watchily.wayool.com/api/webhooks/clerk`.
5. LG TV package apunta a `https://watchily.wayool.com/tv`.

## Estructura

- `apps/web` – Vite SPA (main + `tv` entry)
- `apps/api` – Go API + worker + migraciones
- `deploy/watchily` – Compose, nginx, bootstrap VPS
- `apps/android` / `apps/android-tv` – clientes nativos
- `lg-tv-hosted` / `tizen-tv-hosted` – shells TV → `/tv`
- `docs/schema.md` – schema de datos
- `docs/auth-and-clients.md` – auth por superficie

## LG & Samsung TV

- **Hosted shells**: `lg-tv-hosted/` (IPK) and `tizen-tv-hosted/` (WGT) redirect to `https://watchily.wayool.com/tv`.
- **Scripts**: `npm run tv:package` / `tv:install` (LG); `npm run tizen:package` / `tizen:install` (Samsung).
- **Docs**: [docs/tv-packaging.md](docs/tv-packaging.md), [docs/tv-streaming-urls.md](docs/tv-streaming-urls.md).
- **Entry**: Vite `tv.html` / `/tv` (pairing code + poll against Go).

## CI / quality

- Playwright: `npm run test:e2e` (Vite → Go). Auth suite needs `.env.test` (see `.env.test.example`).
- Go unit: `npm run test:unit:api`
- Web unit: `bun run --cwd apps/web test` (`bun test`)
- Web typecheck / lint / format: `bun run --cwd apps/web typecheck` (`bun check`), `bun run --cwd apps/web lint` (`bun lint`), `bun fmt`
- Lighthouse CI against Vite preview (`.github/workflows/lighthouse.yml`)
- CodeQL (`.github/workflows/codeql.yml`)
- Ops (SLOs, health, uptime, k6): [`docs/OPS.md`](docs/OPS.md)

