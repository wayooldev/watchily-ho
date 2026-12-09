## Context

See proposal.md for why this change exists. The Vite app already rewrites `/api` to `https://api.watchily.wayool.com` and serves `/tv` from `tv.html`. `index.html` and `tv.html` load Geist from Google Fonts. The Go API already serves `/healthz` and `/api/healthz`. WAY-163 adds optional Sentry on web and API; that initialization stays as-is. PostHog is a stub that already exports `app:wat` and does not send events.

## Goals / Non-Goals

**Goals:**

- Put Passward-equivalent security headers on the web deploy, with Watchily hosts and the font hosts the HTML shells already use.
- Give operators one doc for SLOs, probe URLs, an external uptime checklist, and Sentry email alerts.
- Ship k6 smokes that default to localhost and cannot be turned into a load test by accident.

**Non-Goals:**

- Editing Sentry SDK init, scrubbing, sample rates, or CI from WAY-163.
- Creating Sentry, PostHog, or uptime-vendor accounts.
- Enabling PostHog capture. The stub and `app:wat` tag stay.
- Load, soak, or breakpoint tests against any host.

## Decisions

### 1. Merge headers into the existing `apps/web/vercel.json`

Add a `/(.*)` security-header block and a long-cache rule for `/assets/(.*)`. Keep the current install/build commands, `/api` rewrite, `/tv` rewrite, service-worker headers, and manifest headers.

Alternative considered: replace the file with the Passward `vercel.json`. That would drop the monorepo install command and the API/TV rewrites.

### 2. Adapt the Passward CSP instead of inventing a new policy

Start from the Passward policy and change only what Watchily needs:

- `connect-src` uses `https://api.watchily.wayool.com` instead of the Passward API host. Local `http://127.0.0.1:8080` and `http://localhost:8080` stay, matching Passward.
- Clerk, Sentry ingest, and PostHog hosts stay as in Passward. Add `wss://*.clerk.accounts.dev` and `wss://*.clerk.com` so Clerk session sync is not blocked. Passward omits `wss`; Watchily sign-in depends on it.
- `style-src` adds `https://fonts.googleapis.com` and `font-src` adds `https://fonts.gstatic.com` because both HTML shells request Geist from those hosts. Passward does not.
- Do not add `cdn.jsdelivr.net`. The webOSTV script lives in an unused Next-era component; `tv.html` does not load it. Widening `script-src` is not required.

Alternative considered: copy the Passward policy with only the API host swapped. That blocks Geist and can stall Clerk websockets.

### 3. Health contract is already implemented

No new Go route. Extend the existing health test so `/api/healthz` is asserted the same way as `/healthz`. Uptime and k6 both call these URLs.

### 4. k6 lives under `scripts/k6` and is not a CI load job

Two scripts:

- `smoke-health.js` — `GET /healthz` and `GET /api/healthz`.
- `smoke-routes.js` — both health checks, `GET /api/openapi.json`, and `GET /api/lists` with no token (expect 401, no body).

Shared options: `shared-iterations`, `vus: 1`, `iterations: 1`, `maxDuration: 30s`. Default `BASE_URL` is `http://127.0.0.1:8080`. If the host is `api.watchily.wayool.com` or `watchily.wayool.com` and `ALLOW_PROD_SMOKE` is not `1`, fail in `setup()` before requests. Ignore extra VUs or duration env that would turn the run into a stress test by throwing in `setup()`.

Alternative considered: a GitHub Action that hits production on every push. That is recurring traffic and can be mis-tuned into load. Operators run k6 locally.

### 5. SLOs and alerts are documentation, not new infrastructure

`docs/OPS.md` records the targets from the ops-baseline spec, the four health URLs, the external checklist (existing account, 5-minute interval, two failures before alert, no search/webhook/pairing), and the Sentry email checklist (existing org, new production issue, email action). PostHog is one short note: stub remains, tag is `app:wat`, no new org.

### 6. PostHog and Sentry code stay put

Do not edit `apps/web/src/lib/analytics.ts` or `apps/web/src/instrument.ts` or `apps/api/internal/observability`. The ops doc points at the existing tag and the existing Sentry projects.

## Risks / Trade-offs

- [CSP blocks a host we did not list, such as a custom Clerk Frontend API domain] → Policy matches Passward's Clerk hosts plus `wss`. If production Clerk uses a custom domain, add that exact host later; do not widen to all of `*.wayool.com` for scripts.
- [`'unsafe-inline'` in script-src is weaker than a nonce] → Same trade-off as Passward. Vite and Clerk inject inline bootstraps. A nonce needs a dynamic HTML host this static deploy does not have.
- [Vercel headers do not apply on `vite dev`] → Local smoke does not prove CSP. A unit test parses `vercel.json` and asserts the required hosts and that rewrites remain.
- [k6 is not installed on every machine] → Scripts are the deliverable. OPS.md shows the command. Verification runs k6 when the binary exists and otherwise checks the guard with a unit test.
- [Documented 99.5% SLO is not yet measured] → The checklist tells operators how to measure it. This change does not create the monitor account.

## Migration Plan

1. Deploy the web project as today (Vercel root `apps/web`). Headers apply on the next production deploy. Rollback is reverting `vercel.json`.
2. No API restart is required for headers. Health URLs already exist.
3. Operators follow `docs/OPS.md` to attach uptime checks and Sentry email alerts on accounts they already have. Nothing in this change calls those vendors.

## Open Questions

None. Custom Clerk domains, if any, are a follow-up host addition and do not change the smoke or health contract.
