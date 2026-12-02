## Why

Watchily still runs as a Next.js monolith on Vercel (RSC + API + TV standalone HTML + jobs). We want a professional split: **Go API on the Hetzner VPS** (Postgres + Redis already there) and a **Vite frontend on Vercel**, with **Bun** as the JS toolchain. Clerk stays; Neon stops being canonical (data already mirrored on VPS `watchily`). Full cutover — no strangler.

## What Changes

- **BREAKING**: Replace Next.js App Router web + API routes with **Vite (Bun)** SPA on Vercel and **Go HTTP API** on Hetzner.
- **BREAKING**: Canonical Postgres moves from Neon to **VPS `shared-postgres` / database `watchily`** (row counts already match; final sync at cutover).
- Replace Upstash + Inngest with **dedicated Redis** + **Go worker** on the VPS.
- Replace Next `*-standalone` TV HTML with a **first-class Vite TV entry** (same design tokens / look & feel; D-pad shell).
- Keep **Clerk** for web (prebuilt / React SDK) and native Bearer; Go verifies JWTs (JWKS) and hosts Clerk webhooks + TV pairing (`/api/auth/pair/*`).
- Preserve public API path compatibility for Android/TV clients via `api.watchily.wayool.com` and/or Vercel `/api` rewrite.
- Tooling: **Bun** for install/scripts/dev/build/test of the frontend (and Playwright where applicable); Go modules for the API.
- Remove Next.js, Drizzle-on-Neon runtime, Inngest, Upstash from the production path after cutover.
- Update docs/rules (`docs/auth-and-clients.md`, `watchily-context.mdc`, deployment rules) for Go+Vite+Bun+VPS.

## Capabilities

### New Capabilities
- `go-api-backend`: Go HTTP API on Hetzner (lists, library, titles, profile, push, pairing, webhooks) backed by VPS Postgres + Redis; OpenAPI parity with current `/api`.
- `vite-bun-web`: Vite + Bun frontend on Vercel; Clerk React; same visual system (Tailwind tokens, Radix, motion); calls Go API.
- `tv-vite-entry`: Dual-entry TV surface on Vercel replacing Next standalone HTML; pairing UX against Go; look & feel parity with current TV chrome.
- `vps-data-plane`: Canonical Watchily data on VPS Postgres `watchily` + dedicated `watchily-redis`; env cutover; Neon retained only as short backup.

### Modified Capabilities
- _(none required as deltas under `openspec/specs/` baseline for this cut — prior Clerk/Neon specs lived under the migrate change folder; behavior contracts are re-stated in the new capabilities above)_

## Impact

- **Code**: Nearly all of `src/app/**`, `src/inngest/**`, Next middleware/`proxy.ts`; new `apps/web` (or `web/`) Vite+Bun app; new `apps/api` (or `backend/`) Go module; CI/scripts; Playwright base URL + auth helpers.
- **Deps**: Drop Next/Drizzle/Inngest/Upstash from web runtime; add Bun lockfile, Vite, `@clerk/clerk-react`; Go + postgres/redis drivers + Clerk JWT verify.
- **Infra**: nginx vhost `api.watchily.wayool.com` → Go container; `watchily-redis`; Vercel hosts only static/SPA; Clerk Dashboard origins/webhooks; DNS/TLS.
- **Clients**: Android/webOS keep Bearer + pairing contracts; prefer stable `/api` via rewrite or explicit API host in one release.
- **Out of scope**: Rewriting Android Kotlin apps; resurrecting Expo; leaving a Next BFF “temporary” layer.
