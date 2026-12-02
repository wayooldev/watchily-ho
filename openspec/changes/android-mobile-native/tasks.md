## 1. Prerequisites and scaffold

- [x] 1.1 Confirm web Clerk + Neon APIs accept Bearer JWTs for at least profile/lists (`auth()` path) — verify with a manual or scripted request using a Clerk session token
- [x] 1.2 Create Gradle project under `apps/android/` with `app`, `core:network`, `core:auth`, `core:model` modules and `applicationId` `com.watchily.android` — verify project syncs in Android Studio / `./gradlew :app:assembleDebug`
- [x] 1.3 Add Compose, Material 3, Navigation, Ktor, Coil, Clerk Android SDK via version catalog — verify debug build succeeds (Hilt deferred: Clerk needs Kotlin 2.3; use `AppContainer`)
- [x] 1.4 Configure BuildConfig/flavors for API base URL (release → `https://watchily.wayool.com`, debug override documented) — verify base URL resolves as expected in a smoke log or unit check

## 2. Auth and networking core

- [x] 2.1 Implement `TokenProvider` in `core:auth` and Clerk-backed phone implementation — verify token non-null after sign-in in a debug build
- [x] 2.2 Implement `core:network` HTTP client with Bearer interceptor and JSON DTOs in `core:model` for profile, providers, titles, lists — verify `GET /api/profile` or `/api/lists` returns 200 when signed in
- [x] 2.3 Wire Clerk sign-in / sign-up / sign-out UI in `app` — verify cold start signed-out shows welcome; sign-in reaches authenticated shell; sign-out clears session
- [ ] 2.4 Enable Clerk Dashboard native/Android settings and OAuth methods needed (at least email + Google) — verify Google (if enabled) and email sign-in complete on a device/emulator

## 3. Product surfaces (web parity)

- [x] 3.1 Implement signed-out welcome + post-auth Library home with bottom nav (Library, Search, Lists, Settings) — verify nav reaches each top-level destination
- [x] 3.2 Implement Library UI backed by Watchily library/list APIs used by web — verify signed-in user sees their library content
- [x] 3.3 Implement Search (+ popular/discovery as exposed by web APIs) — verify query returns titles and opens title detail
- [x] 3.4 Implement Title detail + sources/Watch now (native intent when available, browser fallback) — verify Watch now launches provider or browser
- [x] 3.5 Implement Lists list/detail/create/add/remove — verify mutations persist and reload correctly
- [x] 3.6 Implement Settings (country, providers, account/session) — verify provider selection saves via API

## 4. TV pair claim

- [x] 4.1 Add pair-claim screen/flow for signed-in users calling Watchily pair-claim APIs — verify valid code claims successfully against a pairing session started on web/TV
- [x] 4.2 Handle invalid/expired codes and require sign-in before claim — verify clear error UX and redirect/gate when signed out
- [x] 4.3 Entry point from Settings (or equivalent) labeled for linking TV — verify discoverable from Settings

## 5. API enrichments (if needed)

- [x] 5.1 If title sources lack Android deep links, enrich web `/api/titles/[id]/sources` (or equivalent) with `androidUrl` when upstream provides it — verify response includes field when available and app prefers it for Watch now
- [x] 5.2 Document any API contract assumptions for mobile in `docs/auth-and-clients.md` — verify doc mentions Bearer + phone pair-claim

## 6. Distribution and Expo removal

- [x] 6.1 Add release signing setup with keystore outside git + `.gitignore` rules — verify docs/`DISTRIBUTION.md` + gitignore; `assembleRelease` when keystore configured
- [x] 6.2 Document sideload install steps and Play Internal testing checklist (package name, signing, Data safety pointers) under `apps/android/` or `docs/` — verify a maintainer can follow without tribal knowledge
- [x] 6.3 Delete `apps/mobile` (Expo) and remove Expo/EAS/`EXPO_PUBLIC_*` as official paths from README, `docs/auth-and-clients.md`, and Cursor rules — verify no remaining “use Expo” guidance for new work
- [ ] 6.4 Sideload release APK on a physical device and smoke: sign-in → library → search → title → list mutation — verify flow works against production (or agreed) API

## 7. Handoff for Android TV

- [x] 7.1 Ensure `core:network`, `core:auth` (TokenProvider), and `core:model` are consumable without phone UI dependencies — verify `:core:*` modules build independently of Clerk UI widgets
- [x] 7.2 Add a short handoff note in `docs/auth-and-clients.md` pointing TV implementers at shared modules and pair-claim on phone — verify doc cross-links exist
