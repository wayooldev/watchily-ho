## Context

See proposal.md for motivation. Authoritative cross-client handoff (from Android mobile decisions): shared Clerk user + same `/api` contracts; monorepo `apps/android` (phone) then `apps/android-tv`; TV reuses `:core:network|auth|model` and Watch now helpers; claim on phone/web only. Product stance: `.cursor/rules/android-tv-native.mdc`, `docs/auth-and-clients.md`.

Web TV: `/tv` → library if signed in, login if not. Pairing APIs: `/api/auth/pair/*` (Clerk Sign-in Tokens after migration). Unified `StreamingSource` today exposes only web `url`; Watchmode `android_url` must be propagated for Watch now.

## Goals / Non-Goals

**Goals:**
- Ship `apps/android-tv` as a real product client (Compose for TV, D-pad, pairing display/exchange, full screen set).
- Consume shared phone core modules; abstract token supply so TV pairing session plugs into the same Bearer interceptor.
- Minimal API deltas: native-safe pairing exchange + `androidUrl` on sources.
- Sideload-first distribution docs; store flavors when submitting.

**Non-Goals:**
- Building or redesigning phone Material UI in this change.
- Claim UI on the TV.
- Email/password as primary TV auth; Clerk mobile widgets as primary TV UX.
- Completing Clerk/Neon migration or the phone app (prerequisites).
- In-app playback of provider content (deep link out only).
- Anonymous browse unless web TV already does that.
- Extending or resurrecting Expo `apps/mobile`.

## Decisions

### 1. Work order (do not reorder casually)
1. Finish web Clerk + Neon migration  
2. Android **mobile** (`apps/android`) — includes pairing **claim** + `:core:*`  
3. Android **TV** (`apps/android-tv`) — this change  
4. JS TV / webOS later  

Planning artifacts for TV may exist in parallel; **implementation apply** waits on migration APIs and phone core modules (or extracts them first if phone change lands modules early).

### 2. Compose for TV over Leanback XML / phone UI
- **Choice:** Jetpack Compose for TV for rows, focus, navigation. Do **not** copy phone bottom nav / Material 3 phone patterns.
- **Alternative:** Leanback XML — only if a hard platform gap appears.

### 3. Auth: TV display + exchange; claim elsewhere
- **Choice:** TV: start pairing → show code → poll → exchange → Clerk session → `getToken()` → Bearer. Phone and web claim the code. Reuse `/api/auth/pair/*`; no second protocol.
- **Token abstraction:** `:core:auth` exposes a token provider interface; phone fills via Clerk Android SDK UI; TV fills via pairing session.
- **Alternative:** Email/password on remote — rejected as product path.

### 4. Monorepo + shared modules
```
apps/android/           # phone — builds first
  app/                  # applicationId com.watchily.android
  core/network/
  core/auth/
  core/model/
apps/android-tv/        # TV — builds second; applicationId com.watchily.tv
```
- Prefer Gradle project deps on `:core:*` rather than copying sources.
- Store flavors `play` / `amazon` later if needed; first QA via sideload APK.

### 5. API client & models
- **Choice:** Reuse `:core:network` + `:core:model` endpoints/DTOs (profile, providers, titles, sources, lists, likes, watch-status, library prefs, etc.). Configurable base URL (prod `https://watchily.wayool.com`).

### 6. Watch now
- **Choice:** Reuse phone intent helpers where possible; prefer `androidUrl`, fallback web `url`. Enrich API from Watchmode/SA. Same region routing (incl. MX/SA).

### 7. applicationId
- Phone: `com.watchily.android`. TV: `com.watchily.tv` (distinct). Never reuse Expo `com.watchily.mobile`.

## Risks / Trade-offs

- [Phone core not ready] → Block TV apply on `:core:*` existence; do not duplicate network/DTO layers “temporarily.”
- [Clerk migration slips] → Auth E2E and store ship gated; additive API fields still OK.
- [Fire TV deep link quirks] → Web URL fallback always; flavor hints only if proven necessary.
- [Bearer acceptance on API] → Same as phone; fix API auth helpers if Clerk JWT path gaps appear.
- [Compose for TV / OEM quirks] → Emulator + physical Android TV + Fire TV stick before store submit.

## Migration Plan

1. Prerequisites green: migration pairing + Bearer; `apps/android` core + claim.
2. Additive `androidUrl` on sources; native pairing exchange body if cookie-only today.
3. Scaffold `apps/android-tv` depending on `:core:*`; pairing display UI; screens; Watch now.
4. Sideload QA → Play Internal / Amazon → production catalogs.
5. Rollback: withhold store release; API additions remain backward compatible.

## Open Questions

- Exact JSON shape of native pairing exchange vs web cookie exchange (single endpoint dual behavior vs dedicated path) — decide at apply; requirement is Bearer-capable credentials on TV.
- Whether SA provides Android deep links worth mapping in v1, or Watchmode-only for `androidUrl` initially.
