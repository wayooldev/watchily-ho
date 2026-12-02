## 1. Prerequisites

- [x] 1.1 Confirm `migrate-supabase-to-clerk-neon` exposes Clerk `auth()` + Bearer JWT on Watchily APIs and Clerk Sign-in Token pairing (`/api/auth/pair/*`) — verify web TV or API smoke: signed-in Bearer call + pair claim/exchange against Clerk
- [x] 1.2 Confirm `apps/android` ships (or lands) shared Gradle modules `:core:network`, `:core:auth` (token provider abstraction), `:core:model`, and pairing **claim** UX — verify TV can depend on those modules without copying sources
- [x] 1.3 Document dependency order in `apps/android-tv` README (migration → phone core → TV) — verify README states the gate clearly

## 2. API deltas (minimal web)

- [x] 2.1 Extend streaming source DTO + Watchmode mapping to expose `androidUrl` when upstream provides `android_url`; keep web `url` — verify `/api/titles/{id}/sources` includes `androidUrl` when available
- [x] 2.2 Map SA Android deep links into `androidUrl` when present; otherwise omit/null — verify MX/region sources still succeed when field absent
- [x] 2.3 Extend pairing exchange so native TV receives Clerk session/`ticket` material usable as Bearer (preserve web cookie path if still needed) — verify exchange response authorizes `/api/profile`

## 3. TV app scaffold

- [x] 3.1 Scaffold `apps/android-tv` with `applicationId` `com.watchily.tv`, leanback launcher, Compose for TV; depend on `:core:network`, `:core:auth`, `:core:model` — verify debug APK assembles
- [x] 3.2 Wire HTTP client via shared network module + TV token provider from pairing session — verify authenticated list/popular call succeeds when session present
- [x] 3.3 Add README: emulator, physical device sideload, later Play/Amazon flavors checklist — verify commands match Gradle tasks

## 4. Auth (display + exchange only)

- [x] 4.1 Pairing UI on TV: start → show code → poll status → exchange → persist session; errors/retry on expiry — verify E2E when claim is done on phone or web (no claim UI on TV)
- [x] 4.2 Cold start: restore session without re-pair when valid; signed-out opens pairing — verify both paths

## 5. Navigation & screens (web TV parity)

- [x] 5.1 Entry gate parity with `/tv`: signed-in → library; signed-out → pairing — verify on emulator
- [x] 5.2 Top-level TV nav: Library, Home/Popular, Search, Settings with D-pad focus (not phone bottom nav) — verify remote reaches every destination
- [x] 5.3 Library: lists/items via shared API models — verify open title detail
- [x] 5.4 Home/Popular: rows from popular API — verify focus across cards
- [x] 5.5 Search: query → results (empty-state popular if web parity requires) — verify known query
- [x] 5.6 Title detail: metadata, regional sources, list actions as API allows — verify sources for user region
- [x] 5.7 Settings: country/region + providers via profile APIs — verify persist across restart
- [x] 5.8 es/en chrome strings — verify locale switch updates nav/settings/pairing copy

## 6. Watch now

- [x] 6.1 Reuse phone Watch now intent helpers where possible; prefer `androidUrl`, fallback web `url` — verify provider app opens when installed and browser/web fallback when not
- [x] 6.2 Document Fire TV / Play deep-link quirks in README — verify section exists

## 7. Hardening & release prep

- [ ] 7.1 Smoke: Android TV emulator + one physical Android TV or Google TV — verify pair (claim on phone/web) → library → search → detail → Watch now
- [ ] 7.2 Smoke on Fire TV (sideload; add `amazon` flavor only if required for store) — verify nav + Watch now fallback
- [x] 7.3 Align `docs/auth-and-clients.md` and `.cursor/rules/android-tv-native.mdc` with module paths and pairing roles — verify docs match
- [ ] 7.4 Sideload QA builds; then Play/Amazon release artifacts per README when catalogs are ready — verify signed APK/AAB builds
