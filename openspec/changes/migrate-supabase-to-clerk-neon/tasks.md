## 1. Foundations

- [x] 1.1 Create Clerk application + Neon project; record publishable/secret keys and `DATABASE_URL` (pooled + direct as needed) — verify dashboards show apps/projects ready
- [x] 1.2 Add npm deps (`@clerk/nextjs`, `drizzle-orm`, `@neondatabase/serverless`, `drizzle-kit`) and update `src/env.ts` + `.env.local.example` for Clerk/Neon — verify `npm install` and env schema parse locally
- [x] 1.3 Add Drizzle schema + `drizzle.config.ts` mirroring current public tables with text Clerk user ids — verify `drizzle-kit generate` succeeds
- [x] 1.4 Apply empty schema to Neon — verify tables exist via Neon console or `drizzle-kit push`/migrate

## 2. Clerk web auth

- [x] 2.1 Install `ClerkProvider`, clerk middleware (compose next-intl + TV routing), and protect API mutations with `auth()` — verify signed-out mutation returns 401 and signed-in page load works on a smoke route
- [x] 2.2 Replace web login/signup/forgot-password UI with Clerk prebuilt components/routes — verify browser can sign up and sign in without Supabase auth calls
- [x] 2.3 Add Clerk `user.created` webhook (and/or lazy profile ensure) writing `profiles` — verify new Clerk user gets a profile row
- [x] 2.4 Remove client/server Supabase auth helpers from web request path once Clerk is sole auth — verify no `@supabase` auth usage on login/middleware critical path

## 3. Data access cutover (web)

- [x] 3.1 Add `src/lib/db` Drizzle client + `requireUserId()` helper — verify unit/smoke import works
- [x] 3.2 Migrate API routes under `src/app/api/**` from Supabase client to Drizzle + Clerk user id — verify key routes (lists, likes, profile, watch-status, push) against Neon with a test user
- [x] 3.3 Migrate RSC/pages that query Supabase (library, lists, settings, title, search auth bits) — verify library UI loads personalized data
- [x] 3.4 Migrate Inngest/admin paths off `createAdminClient` to Drizzle elevated connection — verify one job run against Neon

## 4. TV web pairing (Clerk)

- [x] 4.1 Redesign `pairing_codes` usage: store Clerk user id + exchange token only (no Supabase refresh_token) — verify schema/migration applied
- [x] 4.2 Update pair start/claim/status/exchange to mint/redeem Clerk Sign-in Tokens — verify end-to-end pair on web TV route creates a Clerk session on the TV browser
- [x] 4.3 Update standalone TV login paths that still call Supabase password sign-in — verify TV web can only pair or use agreed Clerk flow (no dead Supabase calls)

## 5. User + data migration

- [x] 5.1 Script: export Supabase Auth users → Clerk `createUser` (batched) with password hasher when available; write `migration_user_map` — verify sample users exist in Clerk Dashboard
- [x] 5.2 Script: copy table data to Neon remapping user ids via map — verify row counts for profiles, lists, list_items, likes, statuses, providers, push_subscriptions
- [x] 5.3 Spot-check 2–3 real accounts (library + providers) on preview deployment — verify content matches pre-migration expectations

## 6. Cutover, cleanup, docs

- [ ] 6.1 Set Vercel production env to Clerk + Neon; deploy; run `npm run build` then confirm deploy ● Ready — verify production login + library smoke
- [ ] 6.2 Remove unused Supabase packages/env from web runtime; update README + `docs/schema.md` + `watchily-context.mdc` — verify docs describe Clerk/Neon/Drizzle and point to `docs/auth-and-clients.md`
- [ ] 6.3 Confirm `docs/auth-and-clients.md` and `native-clients-only.mdc` still match shipped behavior (web prebuilt, TV pairing tokens, no Expo) — verify checklist read-through
- [ ] 6.4 Keep Supabase project read-only backup for agreed window, then schedule decommission — verify rollback notes documented in change folder or ops doc
