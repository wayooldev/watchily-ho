## Why

Watchily depends on Supabase for both Auth and Postgres. We need to split identity (Clerk) from data (Neon + Drizzle) for a clearer SaaS stack aligned with the rest of the portfolio direction, while migrating existing users and tables. Scope of this change is **web only**; native Android / TV clients come in later specs.

## What Changes

- **BREAKING**: Replace Supabase Auth with **Clerk** on the Next.js web app (prebuilt Sign-in/Sign-up UI).
- **BREAKING**: Replace Supabase Postgres + PostgREST client with **Neon** + **Drizzle**.
- Migrate existing Auth users into Clerk and remap `profiles` / FKs from Supabase UUIDs to Clerk `user_…` IDs.
- Migrate all application tables/data from Supabase Postgres to Neon.
- Replace `createClient` / `createAdminClient` / RLS-driven API access with `auth()` + Drizzle queries scoped by `userId`.
- Redesign TV **web** pairing endpoints to use Clerk **Sign-in Tokens** (instead of Supabase refresh tokens), keeping custom TV login for a future JS TV spec; web TV routes that exist today must keep working against Clerk.
- Document client/auth strategy for future native apps (`docs/auth-and-clients.md`); **do not** ship Expo or Android apps in this change.
- Remove Supabase as runtime dependency for web after cutover (env, clients, middleware).

## Capabilities

### New Capabilities
- `clerk-auth-web`: Clerk session auth for the Next.js web app (middleware, prebuilt UI, server `auth()`, webhooks → profiles).
- `neon-drizzle-data`: Neon Postgres access via Drizzle for all former Supabase `public` tables; server-side authorization by Clerk user id.
- `auth-data-migration`: One-time migration of users + table data from Supabase to Clerk/Neon with ID remapping.
- `tv-web-pairing-clerk`: Device pairing / second-screen login for existing web TV surfaces using Clerk Sign-in Tokens.

### Modified Capabilities
- _(none in `openspec/specs/` baseline — capabilities above are new)_

## Impact

- **Code**: `src/lib/supabase/**`, middleware, login/auth UI, nearly all API routes and RSC that call Supabase, Inngest admin paths, TV pair routes, env (`@t3-oss/env-nextjs`).
- **Deps**: add `@clerk/nextjs`, `drizzle-orm`, `drizzle-kit`, `@neondatabase/serverless`; remove `@supabase/ssr`, `@supabase/supabase-js` from web after cutover.
- **Infra**: new Clerk app + Neon project; Vercel env keys; Supabase project retained only until migration verified.
- **Out of scope**: Expo/`apps/mobile`, Android mobile, Android TV, JS TV native shells (documented only).
- **Docs/rules**: `docs/auth-and-clients.md`, `.cursor/rules/native-clients-only.mdc`, `watchily-context.mdc`, `docs/schema.md`.
