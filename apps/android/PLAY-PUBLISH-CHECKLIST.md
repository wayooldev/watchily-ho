# Play publish checklist — Watchily Android (`apps/android`)

Generated for Bloque E (`android-phone-play-publish`). Verify Play Console rules for your account type before scheduling production.

## Done

| Item | Notes |
|------|--------|
| Debug build | `:app:assembleDebug` green (post theme tokens) |
| Lint / unit tests | `lintDebug`, `testDebugUnitTest` green |
| Application id | `com.watchily.android` |
| minSdk / targetSdk | 26 / 36 |
| Edge-to-edge | `enableEdgeToEdge` + nav bar insets |
| ProGuard file present | `app/proguard-rules.pro` (contents need release validation) |
| Auth | Clerk Android UI |
| API base | Production Watchily API |

## Missing / verify

| Item | Notes |
|------|--------|
| Release signing | No `signingConfig` / keystore wired in Gradle yet |
| `minifyEnabled` / R8 release | Not confirmed on for release build type — run r8-analyzer on release |
| Play App Signing | Enroll in Play Console |
| Store listing | Title, short/full description, screenshots phone, feature graphic, icon |
| Privacy policy URL | Required for account/login apps |
| Data safety form | Clerk + network + notifications |
| Closed testing | Personal developer accounts may require 12+ testers for ~14 days before production — **confirm in Play Console for your account** |
| FCM / Firebase | Needed before real push (Bloque D); not required for first closed track if push off |
| Crash reporting | Optional (Sentry/Firebase Crashlytics) |
| VersionCode / VersionName policy | Define release cadence |
| CI release artifact | Optional Play upload from GitHub Actions |

## Suggested order

1. Finish Bloques B–D product gaps.
2. Configure signing + release build with R8; smoke-test on device.
3. Create Play listing + privacy policy.
4. Closed testing track → production when Console allows.
