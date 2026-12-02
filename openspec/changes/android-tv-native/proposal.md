## Why

Watchily needs a real living-room client for Android TV, Google TV, and Fire TV. The hosted web TV shell works, but users expect a native 10-foot app with D-pad focus, store distribution, and Watch now that opens Netflix (and peers) as installed apps. Auth and data after `migrate-supabase-to-clerk-neon` live on Clerk + Neon behind the Watchily API. This change delivers `apps/android-tv` **after** (or gated on) native phone `apps/android` shared `:core:*` modules — not a fork of Expo and not a truncated phone UI.

## What Changes

- Add `apps/android-tv`: Kotlin + Jetpack Compose for TV, remote/D-pad navigation; `applicationId` e.g. `com.watchily.tv` (not Expo `com.watchily.mobile`). Store flavors (`play` / `amazon`) when needed for distribution — not a blocker for first sideload builds.
- **Reuse** Gradle modules from phone (`apps/android`): `:core:network`, `:core:auth` (token provider abstraction), `:core:model` (API DTOs), plus Watch now intent helpers. Do not duplicate HTTP/DTO/auth plumbing.
- Product flow parity with **web TV** (`/tv`): entry → pairing if signed out → **library** → nav (Home/Popular, Library, Search, Settings) → title detail → Watch now. No anonymous browse unless web TV does.
- Auth on TV: display code + poll + exchange only. **Claim UX stays on phone and/or web** (`/tv/pair`). Clerk Sign-in Token (`ticket`) → TV session → `getToken()` → `Authorization: Bearer` on `/api/*`. No email/password as product path; no Clerk mobile prebuilt widgets as primary TV UX.
- Reuse Watchily REST contracts shared with phone/web; touch Next.js only for minimal gaps (native pairing exchange body if needed, `androidUrl` on sources).
- Enrich sources API for Android deep links; Watch now prefers native provider apps.
- README: emulator/device sideload, then Play/Amazon tracks; keep `docs/auth-and-clients.md` aligned.
- Legacy `apps/mobile` (Expo) is deleted / must not be extended.

## Capabilities

### New Capabilities
- `android-tv-app`: Native TV shell — Compose for TV UI, focus navigation, screens (library, popular/home, search, title detail, settings), i18n es/en, depends on shared `:core:*` from `apps/android`, install/publish docs.
- `android-tv-pairing`: TV pairing display + poll + exchange with Clerk Sign-in Tokens; claim remains phone/web; session persisted for Bearer API calls.
- `streaming-source-android-links`: API (+ client) Android-capable watch links (`androidUrl`) alongside web URLs for Watch now.

### Modified Capabilities
- (none — web specs unchanged; Clerk pairing backend owned by `migrate-supabase-to-clerk-neon`; phone app owned by its own change)

## Impact

- **New code**: `apps/android-tv/**` consuming shared modules under `apps/android/core/**` (or extracted `:core:*`).
- **API (minimal)**: native-safe pairing exchange; sources may gain `androidUrl`.
- **Depends on (order)**: (1) `migrate-supabase-to-clerk-neon` Clerk `auth()` + Bearer + Neon APIs + pairing tokens; (2) Android **mobile** `apps/android` including core modules + pairing **claim** UX; (3) this TV app.
- **Does not**: rebuild phone features; Expo; direct Neon/Supabase from client; invent a second pairing protocol.
- **Stores**: sideload QA first; Play TV / Amazon when ready.
