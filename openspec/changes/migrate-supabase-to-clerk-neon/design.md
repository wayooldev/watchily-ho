## Context

See `proposal.md` for motivation. Today Watchily web uses `@supabase/ssr` + `@supabase/supabase-js` for Auth and PostgREST, with RLS and `createAdminClient` for pairing/jobs. Middleware also refreshes Supabase sessions and handles TV rewrites + next-intl. Native mobile/TV apps are not in this change; Expo is explicitly abandoned (`docs/auth-and-clients.md`).

## Goals / Non-Goals

**Goals:**
- Cut web runtime over to Clerk + Neon + Drizzle with full user/data migration.
- Keep existing web + web-TV behaviors (library, lists, pairing) working.
- Leave a clear auth contract for future native clients.

**Non-Goals:**
- Shipping Android mobile, Android TV, or JS TV apps.
- Extending or migrating `apps/mobile` (Expo).
- Neon Data API / Neon Auth as primary path (optional later).
- Perfect zero-downtime multi-region cutover automation beyond a practical dual-run window.

## Decisions

### 1. Drizzle + Neon serverless (not Prisma)
- **Choice:** `drizzle-orm` + `@neondatabase/serverless` (HTTP or Pool as needed on Vercel).
- **Why:** Aligns with Neon/Clerk docs and greenfield serverless; user preference after portfolio review.
- **Alt:** Prisma 7 + adapter-neon (consistent with other Wayool apps) — rejected for this project by product decision.

### 2. AuthZ: app-level first (not Data API RLS day one)
- **Choice:** All DB access through Next server with `auth().userId` filters; elevated `DATABASE_URL` for jobs.
- **Why:** Matches current API-route-centric architecture; simpler migration than re-expressing every RLS policy on Neon Data API.
- **Alt:** Neon Data API + Clerk JWKS + RLS — deferred.

### 3. Web auth UI: Clerk prebuilt
- **Choice:** `<SignIn />` / `<SignUp />` (or Clerk-hosted paths) for browser.
- **Why:** Less custom auth surface; TV keeps custom pairing separately.
- **Alt:** Full custom Clerk flows on web — more work, little benefit now.

### 4. Identity keys: `text` Clerk ids
- **Choice:** `profiles.id` and all `user_id` FKs become Clerk string ids; drop FK to `auth.users`.
- **Why:** Required by Clerk; avoids UUID bridge table forever.
- **Migration:** staging table `migration_user_map(old_uuid, clerk_user_id)`.

### 5. TV pairing: Sign-in Tokens
- **Choice:** Replace stored Supabase `refresh_token` with Clerk `signInTokens.createSignInToken` + ticket redemption on TV.
- **Why:** Official Clerk mechanism for credential-less device login.
- **Alt:** Actor tokens / magic links — worse UX for TV code pairing.

### 6. Middleware composition
- **Choice:** Clerk middleware as outer auth, compose next-intl + existing TV rewrite logic inside (filename per Clerk/Next 16 guidance: `middleware.ts` or `proxy.ts` as required by installed SDK).
- **Why:** Documented Clerk + next-intl pattern; TV behavior must not regress.

### 7. Profile provisioning
- **Choice:** Clerk webhook `user.created` + lazy ensure on first `auth()` use.
- **Why:** Replaces `handle_new_user` trigger on `auth.users`.

## Risks / Trade-offs

- **[Password hash export gaps]** → Mitigation: force reset only for users whose hashes cannot be imported; communicate in release notes.
- **[OAuth account linking mismatches]** → Mitigation: test Google linking; use Clerk external_id / email uniqueness carefully.
- **[Dual-write window bugs]** → Mitigation: single cutover after dry-run on staging Neon + Clerk; feature flag env if needed.
- **[Large API surface rewrite]** → Mitigation: thin `db` module + helper `requireUserId()`; migrate routes systematically per tasks.
- **[TV pairing regression]** → Mitigation: e2e/manual checklist on web TV routes before Supabase teardown.

## Migration Plan

1. Provision Clerk app + Neon project; wire env in Vercel preview.
2. Drizzle schema mirroring current tables with text user ids; apply empty schema on Neon.
3. Export Supabase Auth users → Clerk createUser (batched); build ID map.
4. Export/import table data with remapped ids; verify counts.
5. Deploy web build on Clerk+Neon behind preview; smoke test login, library, pairing.
6. Production cutover; monitor; keep Supabase read-only backup briefly.
7. Remove Supabase clients/env from web; update docs/rules.
8. Rollback: revert Vercel env + previous deployment if critical failure within window.

## Open Questions

- Exact Supabase password hasher parameters available on export (confirm at implementation time).
- Whether to delete or archive `apps/mobile` in a follow-up change (not blocking).
