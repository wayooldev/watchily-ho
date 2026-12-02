## Context

See proposal.md for motivation. Today Watchily is Next 16 on Vercel (RSC pages, ~33 `/api` routes, TV `*-standalone` HTML, Clerk + Drizzle/Neon, Upstash, Inngest). Hetzner already runs nginx + Docker (MangaTrack Go pattern), `shared-postgres` DB `watchily` with matching data vs Neon, and Redis siblings. Constraint locked with product owner: **Go API only on VPS; frontend on Vercel; Bun for JS toolchain; full cutover (no strangler); professional TV surface (not a media-query hack).**

## Goals / Non-Goals

**Goals:**
- Ship `apps/api` (Go) behind `api.watchily.wayool.com` using VPS Postgres + dedicated Redis + worker.
- Ship `apps/web` (Vite + Bun) on Vercel with dual entries `web` + `tv`, preserving look & feel (tokens, TV chrome, Clerk UX).
- Keep Android / webOS API contracts (Bearer + `/api/auth/pair/*` + lists/library/titles).
- Cut Neon/Upstash/Inngest/Next out of the production path after verification.
- E2E Playwright + Clerk test user against real browser; Go unit tests for auth/pairing/lists.

**Non-Goals:**
- Rewriting Kotlin Android phone/TV apps beyond base URL if needed.
- Serving HTML/TV from Go.
- Keeping a Next.js BFF or temporary dual-backend.
- Moving frontend hosting off Vercel.
- Inventing a second pairing protocol.

## Decisions

### 1. Repo layout
```
apps/web/          # Vite + Bun (entries: main, tv)
apps/api/          # Go module (HTTP + worker)
drizzle/           # retained only as migration history / reference until Go migrations own schema
```
- **Alternative:** monorepo root Vite — rejected; clear `apps/*` mirrors Android layout.

### 2. Bun is the JS toolchain
- **Choice:** Bun for `install`, `dev`, `build`, `test` scripts in `apps/web`; commit `bun.lock`. Playwright via `bunx` / package scripts.
- **Alternative:** npm/pnpm — rejected by product direction.
- Node remains only if a specific tool cannot run under Bun; document exceptions.

### 3. API host + client compatibility
- **Choice:** Public API at `https://api.watchily.wayool.com`. Vercel rewrites `https://watchily.wayool.com/api/*` → API host so existing clients keep working the cutover week; native apps move to `api.` in the same release train when practical.
- **Alternative:** API-only on main domain via Vercel proxy forever — workable but hides ownership; prefer explicit API host as source of truth.

### 4. Auth
- Web: `@clerk/clerk-react` (prebuilt Sign-in/Up). Session JWT to API (`Authorization: Bearer`).
- Go: JWKS verify for Bearer; Clerk webhook on Go for profile ensure; pairing start/claim/status/exchange mint/redeem Sign-in Tokens (same behavior as current Next routes).
- **Alternative:** cookie-only session to API — harder cross-origin with Vercel↔Hetzner; Bearer is the native path already.

### 5. Data plane
- Canonical DB: VPS `watchily` (already synced). Final `pg_dump`/`COPY` sync from Neon under brief write freeze, then point Go at VPS and freeze Neon as read-only backup.
- Redis: new `watchily-redis` container (do not share MangaTrack Redis). Rate limit, availability cache, pairing codes TTL, job queue.
- Schema: Go migrations (golang-migrate or goose) generated from current Drizzle schema; no runtime Drizzle.

### 6. Jobs
- Replace Inngest with Go worker in the same compose project (asynq or equivalent on Redis) for watchlist refresh / enrich.
- **Alternative:** cron-only — too weak for retries/observability.

### 7. TV
- Vite dual-entry `tv`: shared UI kit + TV chrome/focus; lg-tv-hosted IPK continues to load `/tv` on the Vercel origin.
- Pairing UI on TV entry; claim remains web/phone.
- **Rejected:** Go-rendered standalone HTML; desktop SPA with CSS-only TV mode.

### 8. Look & feel
- Port `globals.css` tokens, Geist (or equivalent self-hosted), Radix + Framer Motion patterns used today.
- Acceptance gate: side-by-side screenshots library / title / TV home before cutover.

### 9. Frontend env
- `VITE_*` for publishable Clerk, API base, PostHog, VAPID public, site URL.
- Secrets only on Go/VPS and Clerk webhook.

## Risks / Trade-offs

- [Cross-origin Clerk + CORS] → Explicit Clerk allowed origins; Go CORS allowlist for Vercel prod + previews; Bearer preferred over cookie bridging.
- [SEO/landing without RSC] → Accept SPA for app surfaces; optional prerender for marketing home if metrics demand it later (not blocking cutover).
- [VPS 4GB RAM / disk] → Reclaim Docker images before deploy; single API+worker+redis footprint like MangaTrack.
- [Neon drift before cutover] → Freeze writes or final sync checklist; compare row counts + checksum sample.
- [TV focus regressions] → Dedicated E2E + manual webOS install after Vercel Ready (existing tv:package/install flow for shell only).
- [Bun toolchain quirks] → Pin Bun version in `package.json` `packageManager` / CI; fallback documented per tool if needed.

## Migration Plan

1. Scaffold `apps/api` + `apps/web` (Bun); implement Go routes to OpenAPI parity; Vite dual-entry with visual port.
2. Stand up nginx + containers + Redis on VPS; wire Clerk webhook to Go staging host.
3. Final DB sync Neon → VPS; flip Go `DATABASE_URL` to VPS; smoke with e2e user.
4. Point Vercel project at Vite build; add `/api` rewrite; update Clerk URLs.
5. DNS/TLS for `api.watchily.wayool.com`; production smoke (web login, library, pair, Android Bearer).
6. Remove Next/Inngest/Upstash/Neon from runtime; update docs/rules; keep Neon read-only window then decommission.

**Rollback:** Keep previous Vercel Next deployment instant-rollback; DNS API can point away; Neon backup retained until soak period ends.

## Open Questions

- Exact Go router/stack (chi vs echo vs stdlib) — pick at scaffold time; does not change specs.
- Whether Android release in the same week must hard-switch base URL or rely on rewrite only for one cycle.
