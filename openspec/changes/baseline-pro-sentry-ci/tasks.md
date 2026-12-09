## 1. OpenSpec / Linear binding

- [x] 1.1 Confirm proposal frontmatter binds `linear_story_id: WAY-163` and validate change with `openspec validate baseline-pro-sentry-ci --strict`
- [x] 1.2 Move WAY-163 to In Progress and comment that apply started from this OpenSpec change

## 2. Frontend Sentry

- [x] 2.1 Add `@sentry/react` (+ optional `@sentry/vite-plugin`) to `apps/web` and verify install succeeds
- [x] 2.2 Add scrub helper + unit test and Sentry init module; call init from `main.tsx` before render; verify tests pass and boot works without DSN
- [x] 2.3 Wire optional Vite Sentry plugin for source maps when auth token/org/project present; verify `bun run build` succeeds without those vars
- [x] 2.4 Update `apps/web/.env.example` with `VITE_SENTRY_*` / build upload vars

## 3. Go Sentry + rate limit / CORS

- [x] 3.1 Add `internal/observability` (InitSentry, scrub, HTTPMiddleware) with unit test; add `getsentry/sentry-go` dependency
- [x] 3.2 Wire Sentry into `cmd/api` + server handler chain; verify `go test ./...` and boot without DSN
- [x] 3.3 Add Redis rate limiter for titles search/popular (degrade-open); leave Clerk webhook/pairing unblocked; verify unit/handler tests
- [x] 3.4 Confirm CORS allowlist documents Authorization for Clerk; update API/deploy `.env.example` Sentry + CORS notes as needed

## 4. Unified CI

- [x] 4.1 Add `.github/workflows/ci.yml` with FE lint/typecheck/test/build + `go test` + `govulncheck`
- [x] 4.2 Adjust `e2e.yml` to avoid duplicate unit jobs while keeping Playwright smoke; leave codeql/lighthouse intact
- [x] 4.3 Add web `typecheck` script if missing so CI can invoke it explicitly

## 5. Verification

- [x] 5.1 Run FE unit tests, `go test ./...`, and feasible e2e smoke without secrets; fix failures introduced by this change
- [x] 5.2 Mark completed tasks and leave Linear In Progress unless this change is fully archived
