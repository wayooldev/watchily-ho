# Watchily operations

SLOs, health probes, uptime, Sentry email alerts, and k6 smoke for the Vite web app and the Go API. This does not create Sentry, PostHog, or uptime accounts. Sentry SDK setup from WAY-163 stays as it is.

## SLOs

Measured by an external checker the operator already has, over a rolling 30 days:

| Signal | Target |
| --- | --- |
| API health availability | 99.5% of checks return HTTP 200 |
| API health latency | p95 under 800 ms at the checker |
| Web homepage availability | 99.5% of checks return HTTP 200 |

These are operator targets. Nothing in the app enforces them.

## Health URLs

Both routes are unauthenticated. A live API process returns HTTP 200 and JSON `{"ok":true,"service":"watchily-api",...}`.

| Where | URL |
| --- | --- |
| Local | `http://127.0.0.1:8080/healthz` |
| Local | `http://127.0.0.1:8080/api/healthz` |
| Production | `https://api.watchily.wayool.com/healthz` |
| Production | `https://api.watchily.wayool.com/api/healthz` |

`db` and `redis` in the body report whether those clients were configured. They are not a substitute for the `ok` field.

## Uptime checklist

Use an uptime checker the team already owns. Do not create a new monitoring organization for this baseline.

- [ ] Monitor `https://api.watchily.wayool.com/healthz` — HTTP 200 and body contains `"ok":true`
- [ ] Monitor `https://api.watchily.wayool.com/api/healthz` — same expectation
- [ ] Monitor `https://watchily.wayool.com/` — HTTP 200
- [ ] Interval: 5 minutes. Alert after 2 consecutive failures
- [ ] Notify the existing on-call or team email
- [ ] Do not monitor search, popular, Clerk webhooks, or pairing routes

## Sentry email alerts

Use the existing Sentry organization that already receives Watchily web and API events. Do not create a new Sentry organization. Do not change SDK initialization, scrubbing, or sample rates.

- [ ] Confirm the web and API projects already used by WAY-163
- [ ] Issue alert: a new issue in the `production` environment
- [ ] Action: email to the existing team, not a new chat vendor
- [ ] Leave request bodies, cookies, and Authorization headers out of events (the SDK already scrubs them)
- [ ] Send one non-production test event and confirm the email path before relying on it

## PostHog

The web client keeps the stub in `apps/web/src/lib/analytics.ts`. The stable tag is `app:wat` (`ANALYTICS_APP_TAG`). Capture stays off until `VITE_POSTHOG_PROJECT_TOKEN` and `VITE_POSTHOG_HOST` point at the existing Watchily project. Do not create a new PostHog organization.

## k6 smoke

Scripts live in `scripts/k6/`. Each run is one virtual user and one iteration (`maxDuration` 30s). The default base URL is `http://127.0.0.1:8080`.

`smoke-health.js` calls `GET /healthz` and `GET /api/healthz`.

`smoke-routes.js` calls those health routes, `GET /api/openapi.json`, and `GET /api/lists` with no token (expect 401). It does not call search, popular, webhooks, pairing, or any mutating route.

Start the API first (`bun run dev:api`). Then:

```powershell
k6 run scripts/k6/smoke-health.js
k6 run scripts/k6/smoke-routes.js
```

Production hosts (`api.watchily.wayool.com`, `watchily.wayool.com`) are refused unless you set `ALLOW_PROD_SMOKE=1`. That override is still a single iteration. Do not raise VUs, set a duration, or add stages. Those env vars abort the run.

```powershell
$env:ALLOW_PROD_SMOKE = "1"
$env:BASE_URL = "https://api.watchily.wayool.com"
k6 run scripts/k6/smoke-health.js
```

```bash
ALLOW_PROD_SMOKE=1 BASE_URL=https://api.watchily.wayool.com k6 run scripts/k6/smoke-health.js
```

Never use these scripts as a load, soak, or stress test.
