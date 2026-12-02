## Why

Watchily needs a real native Android phone client that shares Clerk identity and Neon-backed APIs with the web app. The Expo app in `apps/mobile` is legacy and must not be extended. With the Clerk + Neon web migration underway, the next product surface is Android mobile (before Android TV and JS TV).

## What Changes

- Add a **native Kotlin** Android phone app under `apps/android/` (Jetpack Compose + Material 3) in the monorepo.
- Authenticate with the **Clerk Android SDK**; call Watchily APIs with `Authorization: Bearer` session JWTs (no direct DB access).
- Deliver **product parity with the authenticated web app**: welcome → sign-in/sign-up → library home, search, title detail, lists, settings (country/providers/account), with mobile-appropriate navigation (top app bar + bottom nav).
- Include **TV pairing claim** on phone (claim a code shown on TV/web pairing flow) so the phone can act as second-screen for future Android TV.
- Ship **sideloadable release APK** for QA and prepare Play Store packaging (signing, applicationId, store checklist).
- **BREAKING / removal**: delete `apps/mobile` (Expo) and remove Expo/EAS/`EXPO_PUBLIC_*` as official client paths from docs/rules.
- Extract shared Gradle modules (`:core:network`, `:core:auth`, `:core:model`) reusable by a future `apps/android-tv`.

## Capabilities

### New Capabilities
- `android-mobile-app`: Native phone app shell, navigation, and feature parity with web authenticated flows (library, search, titles, lists, settings).
- `android-clerk-auth`: Clerk Android SDK sign-in/sign-up/session and Bearer token attachment to Watchily API calls.
- `android-tv-pair-claim`: Phone UI and API usage to claim a TV/device pairing code for Clerk Sign-in Token flows.
- `android-distribution`: Release APK sideload path plus Play Store readiness (applicationId, signing, listing checklist).

### Modified Capabilities
- _(none — no existing `openspec/specs/` baselines for native clients)_

## Impact

- **Code**: new `apps/android/**`; delete `apps/mobile/**`; docs (`docs/auth-and-clients.md`, README); Cursor rules (`native-clients-only.mdc`, `watchily-context.mdc`).
- **Deps**: Clerk Android SDK, Compose/Material3, Navigation, Hilt, Ktor or Retrofit, Coil — no Expo.
- **API**: depends on post-migration web APIs accepting Clerk Bearer JWTs via `auth()`; may need small enrichments (e.g. Android deep links for Watch now) documented in design/tasks.
- **Out of scope**: Android TV shell (`apps/android-tv`), webOS, new web-only features, implementing before Clerk+Neon API cutover is usable.
- **Prerequisite**: `migrate-supabase-to-clerk-neon` must expose Clerk-authenticated `/api/*` before apply implementation ships.
