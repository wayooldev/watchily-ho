## Context

Watchily’s Go API and Vite SPA already match the Wayool hosting split used by MangaTrack/Passward. CORS allowlisting exists; Redis is wired for jobs/pairing smoke but not search rate limits. Sentry DSN placeholders appear in API/deploy env examples but are not initialized. Existing workflows cover e2e smoke, CodeQL, and Lighthouse; there is no unified `ci.yml` with `govulncheck`.

## Goals / Non-Goals

**Goals:**
- DSN-optional Sentry on FE and Go with scrubbing aligned to Passward
- Unified CI gate for FE + Go + govulncheck
- Enable degrade-open Redis rate limits on expensive title routes; document CORS

**Non-Goals:**
- PostHog / product analytics
- Product UI rebuilds
- Migrating e2e secrets or rewriting CodeQL/Lighthouse
- Archiving this change in the same apply session unless explicitly requested after green tests

## Decisions

1. **FE Sentry = Passward SPA pattern**  
   `@sentry/react` init in `instrument`/`sentry` module + scrub helper + optional `@sentry/vite-plugin` when org/project/auth token present. Prefer `VITE_SENTRY_DSN` (optional `SENTRY_*` build upload vars).  
   *Alternatives:* `@sentry/browser` only — rejected; React integration matches peer apps.

2. **Go Sentry = `internal/observability` package**  
   Mirror Passward’s scrub + `HTTPMiddleware`; init from `SENTRY_DSN` / `GO_SENTRY_DSN` in `cmd/api`. Capture panics via middleware; keep boot no-op without DSN.  
   *Alternatives:* logs-only — rejected (issue requires Sentry).

3. **Rate limit search/popular only**  
   Fixed-window Redis limiter (MangaTrack-style) keyed by authenticated user id when present else client IP. Do not wrap Clerk webhooks or pairing exchange. Degrade open if Redis missing.  
   *Alternatives:* global middleware — rejected (risk to Clerk webhook delivery).

4. **Unified `ci.yml`; keep e2e/codeql/lighthouse**  
   New workflow runs web lint/typecheck/test/build and `go test` + `govulncheck` in `apps/api`. Leave e2e smoke workflow; remove duplicate unit jobs from `e2e.yml` to avoid double work.  
   *Alternatives:* only extend e2e.yml — rejected; want a clear CI name/gate.

5. **Env docs**  
   Document Sentry vars in `apps/web/.env.example`, `apps/api/.env.example`, and `deploy/watchily/.env.example`. No secrets committed.

## Risks / Trade-offs

- [Missing real Sentry projects/DSNs] → Code remains DSN-optional; operators set DSNs later  
- [govulncheck fails on transitive CVE] → Fix or pin; document minimal allowlist only if unavoidable  
- [Rate limit too aggressive for search UX] → Start with generous window; degrade open without Redis  
- [Vite plugin needs auth token in CI] → Plugin only activates when token+org+project set; build works without upload  

## Migration Plan

1. Ship code with empty DSN (no behavior change in prod telemetry)  
2. Create Sentry projects; set `VITE_SENTRY_DSN` on Vercel and `SENTRY_DSN` on VPS  
3. Confirm CORS origins include Vercel prod (+ previews if needed)  
4. Ensure VPS `REDIS_URL` set so search limits activate  

## Open Questions

- None blocking implementation; DSN values are operator secrets, not code blockers.
