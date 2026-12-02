# Bingely Android (phone)

Native Kotlin + Jetpack Compose client. Auth: Clerk Android SDK. Data: Bingely HTTP API only.

UI targets **visual parity with the phone PWA**: dark blue/amber tokens, Bingely header (Search / Library / menu → Settings), poster grids, library filters/collapse/reorder, provider chips, push toggle (local + device register), nav animations, EN default with in-app ES, Google sign-in on welcome.

## Prerequisites

- Android Studio (or JDK 17+) and Android SDK
- Clerk **Native API** enabled for the application
- Google OAuth enabled in Clerk Dashboard (SSO) so **Continue with Google** works on device
- `CLERK_PUBLISHABLE_KEY` in `local.properties` (see `local.properties.example`)

## Setup

```bash
cd apps/android
cp local.properties.example local.properties
# set sdk.dir and CLERK_PUBLISHABLE_KEY=pk_test_...
./gradlew :app:assembleDebug
```

Debug API base URL defaults to `https://watchily.wayool.com`. Override with Gradle property:

```bash
./gradlew :app:assembleDebug -PDEBUG_API_BASE_URL=http://10.0.2.2:3001
```

## Modules

| Module | Role |
|--------|------|
| `:app` | Phone UI + Clerk AuthView |
| `:core:auth` | `TokenProvider` (no Clerk UI) |
| `:core:network` | Ktor client + `WatchilyApi` |
| `:core:model` | API DTOs |

Future `apps/android-tv` should depend on `:core:*` only.

## Release / sideload

1. Create a release keystore **outside** git (never commit `.jks` / passwords).
2. Configure signing in `app/build.gradle.kts` or `keystore.properties` (gitignored).
3. `./gradlew :app:assembleRelease`
4. Install: `adb install -r app/build/outputs/apk/release/app-release.apk`

### Play Internal testing checklist

- Package: `com.Bingely.android`
- App signing by Play App Signing
- Privacy policy URL + Data safety form (Clerk account data, crash logs if any)
- Screenshots for phone
- Upload AAB from `./gradlew :app:bundleRelease` when ready

## Pair TV

Settings → **Link TV with pairing code** — claims `/api/auth/pair/claim` (requires signed-in session). Pairing backend must use Clerk Sign-in Tokens (see web migration).
