## Context

See proposal.md for motivation. Web auth/data are moving to Clerk + Neon + Drizzle (`migrate-supabase-to-clerk-neon`). Native clients must not use Supabase Auth, Expo, or direct DB access. Strategy already documented in `docs/auth-and-clients.md` and `.cursor/rules/native-clients-only.mdc`. Legacy Expo lives in `apps/mobile` and will be removed. Future Android TV (`apps/android-tv`) will reuse phone core modules and rely on phone/web for pairing claim.

## Goals / Non-Goals

**Goals:**
- Scaffold a production-oriented monorepo Android phone app with shared `:core:*` modules.
- Clerk session on device → Bearer JWT → existing Watchily `/api/*` contracts (post-migration).
- Feature parity with authenticated web (library-centric product), adapted for phone UX.
- Phone can claim TV pairing codes.
- Sideload release APK + Play-ready packaging hygiene.
- Delete Expo client and stop documenting it as a path.

**Non-Goals:**
- Implementing Android TV UI shell in this change.
- Changing Neon schema beyond what mobile needs from existing web APIs (except optional Watch-now deep-link enrichment if missing).
- Shipping to Play production listing as a hard gate (Internal testing readiness is enough; production publish can follow).
- Offline-first sync or local SQLite as source of truth.

## Decisions

### D1: Monorepo location `apps/android/`
- **Choice**: Keep phone app in this repo next to the API it consumes.
- **Why**: Single source of API contracts/docs; easier shared CI later; matches agreed client order.
- **Alternatives**: Separate `watchily-android` repo — cleaner Gradle isolation, worse cross-doc drift.

### D2: Stack — Kotlin, Compose, Material 3, Ktor, Coil, Navigation Compose; manual `AppContainer` DI
- **Choice**: Industry Compose stack. **Hilt deferred**: Clerk Android 1.1.x requires Kotlin ~2.3 metadata; Hilt versions that understand it need AGP 9+.
- **Why**: Unblocks shipping; reintroduce Hilt when AGP/Hilt catch up or use Koin later.
- **Alternatives**: Views/XML (legacy); force older Clerk (lose current SDK); React Native/Expo (rejected).

### D3: Module split for TV reuse
```
apps/android/
  app/                 # phone UI + Clerk UI integration
  core/network/        # HTTP, base URL, Bearer interceptor
  core/auth/           # TokenProvider interface + Clerk-backed impl for phone
  core/model/          # API DTOs
```
- **Why**: Android TV will swap UI + TokenProvider (pairing session) without rewriting networking/models.
- **Alternatives**: Single-module app — faster start, painful TV duplication.

### D4: Auth UI — Clerk Android SDK (prebuilt/components)
- **Choice**: Use Clerk’s Android SDK UI for sign-in/sign-up/account (email + OAuth methods enabled in Clerk Dashboard, at least email and Google to match web intent).
- **Why**: Same IdP as web; less custom auth surface; TV will not use these widgets.
- **Alternatives**: Fully custom Clerk flows on phone — more brand control, more cost; not needed for v1 parity.

### D5: Navigation — library home + bottom nav
- **Choice**: After auth, Library is home. Bottom navigation: Library · Search · Lists · Settings; title detail and list detail as stack destinations. Compact welcome when signed out (brand + CTA), not a long marketing landing.
- **Why**: Matches web information architecture with Android-native patterns; web phone header already collapses to a menu.
- **Alternatives**: Pixel-clone web header-only — awkward thumbs reach.

### D6: API base URL
- **Choice**: Build flavors or BuildConfig: debug → configurable (local/staging), release → `https://watchily.wayool.com`.
- **Why**: Sideload QA against production after cutover; local against Next.js when developing APIs.

### D7: Watch now
- **Choice**: Prefer Android intents / provider deep links when API exposes them; else open HTTPS URL in browser. If API lacks `android_url` (or equivalent), add a small web API enrichment task rather than scraping in the app.
- **Why**: Keeps deep-link logic server-side and reusable by TV.

### D8: Remove Expo in this change
- **Choice**: Delete `apps/mobile` and scrub docs/rules that treat Expo as current.
- **Why**: Avoid two mobile clients; policy already forbids extending Expo.
- **Alternatives**: Archive-only folder — still confuses contributors.

### D9: Distribution
- **Choice**: `assembleRelease` (or bundle) with keystore outside git; document sideload install; Play Console Internal testing checklist in docs/tasks.
- **applicationId**: `com.watchily.android` (distinct from Expo `com.watchily.mobile` and future TV id).

### D10: Implementation gate
- **Choice**: Do not treat apply as done until web APIs authenticate via Clerk Bearer. Scaffold/docs/deletion of Expo can proceed earlier; feature wiring waits on migration sections 2–3+.

## Risks / Trade-offs

- [Migration not finished] → App scaffold + docs first; block authenticated E2E until `auth()` + Bearer work on `/api/*`.
- [Clerk Android SDK vs TV pairing mismatch] → Keep `TokenProvider` abstract; phone uses Clerk SDK, TV later uses Sign-in Token session.
- [API contract drift from Expo-era client] → Re-derive DTOs from current OpenAPI/`/api` routes post-migration, not from old Expo `lib/api.ts` alone.
- [Play Store policy / Data safety] → Checklist task; defer production publish if listing incomplete.
- [Monorepo Gradle noise for web-only contributors] → Document that `apps/android` is optional to build for web work.

## Migration Plan

1. Complete (or sufficiently complete) Clerk+Neon API auth on web.
2. Scaffold `apps/android` + core modules; wire Clerk + one authenticated smoke call (`GET /api/lists` or `/api/profile`).
3. Implement screens to web parity; add pair-claim.
4. Delete `apps/mobile`; update docs/rules.
5. Produce signed release APK for sideload; optional Play Internal upload.
6. Rollback: keep previous web deploy unaffected; Android is additive until Play publish. Expo removal is irreversible in-repo — recover from git history if needed.

## Open Questions

- Exact Clerk OAuth providers enabled for Android (Google required; Apple only if pursuing iOS later — out of scope).
- Whether debug builds default to production API or local Next.js (default: production URL with override property).
