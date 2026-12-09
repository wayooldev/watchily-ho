---
linear_story_id: WAY-170
linear_story_identifier: WAY-170
linear_story_title: "[WAT] Ops baseline: CSP, SLOs, uptime, k6 smoke, Sentry alerts"
linear_story_url: https://linear.app/wayool/issue/WAY-170/wat-ops-baseline-csp-slos-uptime-k6-smoke-sentry-alerts
linear_story_state: In Progress
linear_team: Wayool
linear_project: watchily-ho
---

## Why

Watchily can report errors (WAY-163) but still ships the web app without a Content-Security-Policy and has no written SLOs, uptime checks, or safe smoke probes. Operators cannot tell whether production is healthy or whether a new Sentry issue should page someone by email.

## What Changes

- Add CSP and baseline security headers on the Vite app (`apps/web/vercel.json`), adapted from the Passward header set for the Watchily API host, Clerk, Sentry, and PostHog. Existing API rewrites and service-worker headers stay.
- Document SLOs, health URLs (`/healthz` and `/api/healthz`), an external uptime checklist, and a Sentry email-alert checklist in `docs/OPS.md`. No new Sentry or PostHog organization.
- Add k6 smoke scripts for health and other safe read-only routes. Scripts must refuse production stress (single iteration only, and only with an explicit override).
- Keep the existing PostHog stub and its `app:wat` tag. Do not initialize a new analytics project.
- Do not change WAY-163 Sentry initialization, scrubbing, or CI. This change only adds the alert runbook on top.

## Capabilities

### New Capabilities

- `ops-baseline`: Written SLOs, health probe URLs, external uptime checklist, Sentry email-alert checklist, and k6 smoke constraints that never stress production.

### Modified Capabilities

- `vite-bun-web`: Production web responses include CSP and companion security headers without dropping the existing `/api` rewrite.
- `go-api-backend`: Unauthenticated health probes stay available at `/healthz` and `/api/healthz` for uptime and k6.

## Impact

- `apps/web/vercel.json` header block only. No new frontend dependencies.
- `docs/OPS.md` and `scripts/k6/` smoke scripts. k6 is an operator tool, not a production dependency.
- Go health handlers already exist; this change locks their public contract. No schema, auth, or billing changes.
- PostHog remains the current stub (`app:wat`). Sentry SDK code from WAY-163 is untouched.
