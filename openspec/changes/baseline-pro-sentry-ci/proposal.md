---
linear_story_id: WAY-163
linear_story_identifier: WAY-163
linear_story_title: "[WAT] Baseline pro: Sentry FE+Go, CI unificado, govulncheck"
linear_story_url: https://linear.app/wayool/issue/WAY-163/wat-baseline-pro-sentry-fego-ci-unificado-govulncheck
linear_story_state: In Progress
linear_team: Wayool
linear_project: watchily-ho
---

## Why

Watchily already runs the canonical Wayool stack (Vite+Bun + Go/Postgres Hetzner + Clerk) but lacks production error reporting on FE/API and a single CI gate with Go vulnerability scanning. Closing that gap matches MangaTrack/Passward baselines without product UI work or paid analytics.

## What Changes

- Optional Sentry on `apps/web` (`@sentry/react` + Vite plugin) with basic PII/secret scrubbing; no-op without DSN
- Optional Sentry on `apps/api` (`getsentry/sentry-go` under `internal/observability`) with HTTP middleware + scrubbing; no-op without DSN
- Unified `.github/workflows/ci.yml`: FE lint/typecheck/test/build + `go test` + `govulncheck` (keep e2e/codeql/lighthouse)
- Enable Redis-backed rate limiting on expensive title search/popular routes (degrade-open when Redis unset); document CORS allowlist behavior
- Update `.env.example` files (web + API + deploy) with Sentry vars

## Capabilities

### New Capabilities
- `observability`: Sentry FE+Go initialization, scrubbing, and DSN-optional boot behavior
- `ci-quality-gates`: Unified CI workflow expectations including govulncheck

### Modified Capabilities
- `go-api-backend`: Rate limiting on abuse-prone/expensive authenticated search routes; CORS allowlist remains required
- `vite-bun-web`: Optional browser Sentry when DSN present
- `vps-data-plane`: Rate limiting uses VPS Redis (already required); wire it for search

## Impact

- Dependencies: `@sentry/react`, `@sentry/vite-plugin` (web); `github.com/getsentry/sentry-go` (api)
- Runtime: DSN-optional; missing DSN must not break Clerk auth or API boot
- CI: new `ci.yml`; e2e smoke/codeql/lighthouse remain
- Out of scope: PostHog, product UI rebuilds
