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

- **Web**: Vite + Bun + React + Tailwind (`apps/web`) en Vercel
- **API**: Go en Hetzner (`apps/api`) en `https://api.watchily.wayool.com`
- **Auth**: Clerk (Bearer JWT + webhook)
- **DB / jobs**: Postgres + Redis en VPS (`deploy/watchily/`)
- **Streaming data**: Watchmode + Streaming Availability / movieofthenight

Auth/clientes: [`docs/auth-and-clients.md`](docs/auth-and-clients.md). Cutover: `openspec/changes/migrate-next-to-go-vite`.

## Setup

### Frontend (`apps/web`)

```bash
cd apps/web
cp .env.local.example .env.local   # VITE_CLERK_PUBLISHABLE_KEY, etc.
bun install
bun run dev                        # http://localhost:5173
```

### API (`apps/api` / VPS)

```bash
cd apps/api
cp .env.example .env               # DATABASE_URL, CLERK_*, REDIS_URL, provider keys
go test ./...
# Producción: deploy/watchily compose + nginx TLS en api.watchily.wayool.com
```

Nunca pongas `DATABASE_URL`, `CLERK_SECRET_KEY` ni webhook secrets en Vercel frontend. Solo `VITE_*` publishable.

## Deploy

1. **Vercel** proyecto `watchily-ho`, Root Directory `apps/web`, build `bun run build`, output `dist`.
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
- Web unit: `npm run test:unit`
- Lighthouse CI against Vite preview (`.github/workflows/lighthouse.yml`)
- CodeQL (`.github/workflows/codeql.yml`)

