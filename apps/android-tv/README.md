# Watchily Android TV

Native Kotlin + Jetpack Compose for TV. Targets Android TV / Google TV / Fire TV (same APK; store flavors later).

**Auth:** pairing only (show code → claim on phone or [web](https://watchily.wayool.com/tv/pair) → Clerk Sign-in Token).  
**Data:** Watchily HTTP API + Bearer Clerk JWT. Reuses `apps/android` `:core:network`, `:core:auth`, `:core:model`.

## Dependency order (do not skip)

1. Web Clerk + Neon migration (API + `/api/auth/pair/*` Sign-in Tokens)
2. Android phone `apps/android` (shared `:core:*` + pairing **claim** UX)
3. **This app** (`apps/android-tv`) — pairing display + exchange

## Setup

```bash
cd apps/android-tv
cp local.properties.example local.properties
# sdk.dir=... and CLERK_PUBLISHABLE_KEY=pk_test_...
# Or copy from apps/android/local.properties
./gradlew :app:assembleDebug
```

Debug API base URL override:

```bash
./gradlew :app:assembleDebug -PDEBUG_API_BASE_URL=http://10.0.2.2:3000
```

## Install (emulator / device)

```bash
# Android TV emulator (API 34+ with Google TV / Android TV system image)
./gradlew :app:installDebug
adb shell am start -n com.watchily.tv/.MainActivity
```

Sideload release APK after signing (same mindset as phone `DISTRIBUTION.md`).

## Modules

| Path | Role |
|------|------|
| `:app` | TV UI (Compose for TV), pairing, screens |
| `:core:*` | Pointed at `../android/core/*` — **do not fork** |

`applicationId`: `com.watchily.tv` (not Expo `com.watchily.mobile`).

## Pairing flow

1. TV calls `POST /api/auth/pair/start` → shows 6-digit code  
2. Phone Settings → Link TV, or web `/tv/pair` → `POST /api/auth/pair/claim`  
3. TV polls status → `POST /api/auth/pair/exchange` → `{ ticket }`  
4. Clerk `signInWithTicket(ticket)` → session → Bearer on `/api/*`

## Watch now

Prefers `androidUrl` from sources API, then web `url`. Browser / unresolved intents fall back.

### Fire TV / Play notes

- Package names for Netflix/Disney+/Prime can differ on Fire OS; always keep web URL fallback.
- Leanback launcher required; `touchscreen` not required.
- Add `play` / `amazon` product flavors when submitting to each store (not required for sideload QA).

## Publish checklist (later)

- [ ] Sideload QA on physical Android TV + Fire TV stick  
- [ ] Play Console TV form factor / Leanback  
- [ ] Amazon Appstore Fire TV submission  
- [ ] Privacy / Data safety aligned with phone  
