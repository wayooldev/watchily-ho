## 1. Proposal binding

- [x] 1.1 Confirm proposal frontmatter binds `linear_story_id: WAY-170` and verify `openspec validate ops-baseline-sentry-csp-k6 --strict` passes

## 2. Web security headers

- [x] 2.1 Add CSP and companion security headers to `apps/web/vercel.json`, keeping the existing `/api` and `/tv` rewrites, and verify a unit test asserts the Watchily API host, Clerk, Sentry, PostHog, Google Fonts, and both rewrites

## 3. Health probes

- [x] 3.1 Extend the Go health test to cover `GET /api/healthz` as well as `GET /healthz` and verify `go test` for the httpapi package passes

## 4. Ops document

- [x] 4.1 Add `docs/OPS.md` with the SLO targets, local and production health URLs, external uptime checklist, Sentry email-alert checklist, PostHog `app:wat` stub note, and k6 commands, and verify each of those sections is present

## 5. k6 smoke

- [x] 5.1 Add `scripts/k6/smoke-health.js` and `scripts/k6/smoke-routes.js` with a one-iteration guard that refuses production unless `ALLOW_PROD_SMOKE=1`, and verify a unit test asserts the guard, the safe routes, and the absence of search, webhook, and pairing calls

## 6. Close-out

- [x] 6.1 Link `docs/OPS.md` from the README deploy or quality section and verify `openspec validate ops-baseline-sentry-csp-k6 --strict` still passes
