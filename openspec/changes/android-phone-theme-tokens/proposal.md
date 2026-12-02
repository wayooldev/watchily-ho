## Why

The Android phone app still uses a partial “Bingely” dark theme with hardcoded colors, sizes, and shapes. Building more screens on top of that forces a full rewrite later. Paridad visual con la PWA exige tokens de marca (globals.css) en Material 3 antes de cerrar pantallas.

## What Changes

- Port web design tokens (`src/app/globals.css`, Geist fonts from `layout.tsx`) into `apps/android` `ui/theme/` (`Color.kt`, `Type.kt`, `Shape.kt`, `Spacing.kt`, `Theme.kt`).
- Replace `BingelyTheme` / hardcoded `Color(0x…)`, literal `dp`/`sp`, and ad-hoc `TextStyle` outside the theme package with `MaterialTheme` + `WatchilySpacing`.
- Dynamic color: parameter on `WatchilyTheme`, **default false** (keep brand identity).
- Edge-to-edge / system bar insets review for targetSdk 36.
- Light + dark `@Preview` on each screen; keep screen structure unchanged.
- Verify with `:app:assembleDebug`, `lintDebug`, `testDebugUnitTest`.

## Capabilities

### New Capabilities

- `android-phone-theme`: Material 3 theme and design tokens for the Watchily Android phone app, aligned with the PWA dark-first brand.

### Modified Capabilities

- (none)

## Impact

- `apps/android/app/.../ui/theme/*` and all Compose screens/components under `:app` that reference `BingelyColors` or literals.
- No new Gradle dependencies; no API/backend changes.
- Closes AGENTS.md open decision **dynamic color** for v1 (off by default).
