## Why

Settings (locale, country, providers) is still incomplete versus the PWA, and push is a local stub without real FCM. Closing Settings + real push is required for phone parity and retention features the web already has.

## What Changes

- Complete Settings UI/behavior vs web (locale, country, providers, profile save).
- Push plan in two parts: additive backend (register token + send) then Android (channel, `POST_NOTIFICATIONS`, FCM token).
- Backend before Android client work; API must remain backward-compatible.

## Capabilities

### New Capabilities

- `android-phone-settings-push`: Settings parity and real Android push registration/delivery for Watchily phone.

### Modified Capabilities

- (none)

## Impact

- Web API routes for push (additive); `apps/android` settings + push modules; Vercel env for FCM if needed.
