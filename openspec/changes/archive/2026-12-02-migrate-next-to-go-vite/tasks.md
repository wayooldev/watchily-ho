## 1. Foundations

- [x] 1.1 Scaffold `apps/api` Go module + HTTP health endpoint and verify `go test ./...` passes in that module
- [x] 1.2 Scaffold `apps/web` Vite + React + TypeScript with Bun (`bun install`, dual entries stubs `main`/`tv`) and verify `bun run build` emits assets
- [x] 1.3 Add Docker Compose for `watchily-api`, optional worker, and `watchily-redis`; verify containers start healthy on VPS or local Docker
- [x] 1.4 Document env split (Vercel `VITE_*` vs VPS secrets) in `.env` examples and verify examples list `DATABASE_URL` only for API

## 2. Data plane

- [x] 2.1 Add Go SQL migrations mirroring current Watchily schema and verify migrate-up against empty local/VPS schema succeeds
- [x] 2.2 Run final Neon → VPS sync checklist (counts + sample IDs) and verify critical tables match before enabling Go writes
- [x] 2.3 Point API `DATABASE_URL` at VPS `watchily` and verify a smoke query returns existing profiles
- [x] 2.4 Wire Redis client for rate limit/pairing/jobs and verify ping + a TTL key round-trip

## 3. Go API + auth

- [x] 3.1 Implement Clerk JWT verification (Bearer) middleware and verify invalid token → 401, valid e2e user → user id
- [x] 3.2 Port domain routes (lists, list items, reorder, likes, watch-status, profile, providers, library prefs) and verify unit/handler tests + manual smoke with Bearer
- [x] 3.3 Port titles search/popular/detail/sources (+ enrich) and verify responses match prior OpenAPI shapes for key fields
- [x] 3.4 Implement pairing start/claim/status/exchange with Clerk Sign-in Tokens and verify end-to-end pair against a test user
- [x] 3.5 Implement Clerk webhook `user.created` (signature verify + profile ensure) and verify a synthetic/signed event creates a profile
- [x] 3.6 Implement push subscribe/test/android routes needed for parity and verify authorized smoke or unit coverage
- [x] 3.7 Replace Inngest watchlist/enrich with Go worker + Redis queue and verify one job completes against VPS data
- [x] 3.8 Publish/update OpenAPI from Go routes and verify document lists the critical paths

## 4. Vite + Bun web

- [x] 4.1 Port design tokens (`globals.css`), layout container rules, header/footer, and core pages (home/library/search/lists/title/settings) and verify `bun run build` + visual smoke
- [x] 4.2 Integrate `@clerk/clerk-react` sign-in/up and API client with Bearer and verify signed-in library loads from Go
- [x] 4.3 Port i18n (en/es) client-side and verify locale switch still shows translated strings on key screens
- [x] 4.4 Add Vercel project config for Vite/Bun build + `/api` rewrite to `api.watchily.wayool.com` and verify preview serves SPA and proxies API

## 5. TV Vite entry

- [x] 5.1 Implement `tv` entry with TV chrome, focus/D-pad navigation, and library/search/title flows calling Go and verify keyboard/TV remote smoke
- [x] 5.2 Implement TV pairing UI (code + poll + exchange) against Go and verify session reaches library
- [x] 5.3 Point `lg-tv-hosted` at Vercel `/tv` and verify package/install still launches the TV entry
- [x] 5.4 Remove dependence on Next `*-standalone` handlers and verify production TV paths no longer require them

## 6. Infra cutover

- [x] 6.1 Configure nginx + TLS for `api.watchily.wayool.com` → Go and verify HTTPS health + CORS for Vercel origin
- [x] 6.2 Move production secrets to VPS Go env; set Vercel to publishable-only + API URL; verify no `DATABASE_URL` on Vercel frontend
- [x] 6.3 Update Clerk Dashboard (allowed origins, redirect URLs, webhook URL to Go) and verify login + webhook delivery
- [x] 6.4 Production cutover: DNS/Vercel deploy, final sync if needed, smoke login/library/pair; verify `vercel` frontend Ready and API healthy
- [x] 6.5 Reclaim VPS Docker disk as needed and verify API+redis+worker stable under memory budget

## 7. Tests + cleanup

- [x] 7.1 Go unit tests for auth, pairing state machine, and list handlers — verify `go test ./...` green
- [x] 7.2 Frontend unit tests under Bun for critical hooks/components — verify `bun test` (or package script) green
- [x] 7.3 Playwright E2E (provision Clerk test user if needed) against Vite+Go — verify login, library, and one mutation in a real browser
  - Smoke 11 passed; authenticated 5 passed (Bearer JWT + likes mutation). CI workflow updated for Vite/Bun/Go.
- [x] 7.4 Visual QA checklist (web library/title + TV home) signed off — verify screenshots attached or noted in change folder
  - See `qa/NOTES.md` + `qa/web-home.png`, `qa/web-search.png`, `qa/tv-home.png`
- [x] 7.5 Remove Next/Inngest/Upstash/Neon from production runtime path; update `docs/auth-and-clients.md`, `watchily-context.mdc`, README, deployment rules — verify docs describe Go+Vite+Bun+VPS
  - Production path is Vite+Go (Vercel rootDirectory `apps/web`). Root `npm run dev/build` point at `apps/web`. Next/Inngest/drizzle/src app tree hard-deleted from repo; `supabase/` folder also removed (SQL canónico en `apps/api/migrations/`).
- [x] 7.6 Schedule Neon read-only backup window then decommission — verify rollback notes exist in change folder or ops doc

