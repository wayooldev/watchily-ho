## Why

Library, Search, and Title detail are “casi” done but not at PWA parity. With theme tokens in place (Bloque A), these three screens are the highest-traffic product surface and must close functional and UX gaps before Lists/Settings polish.

## What Changes

- Gap analysis vs web for Library, Search, Title detail (+ Watch now).
- Close non-deliberate gaps (actions, empty/error/offline states, filters, Watch now deep links).
- Update `apps/android/PLAN-port-paridad.md` matrix rows for those screens.
- Keep API changes additive only; no screen redesign beyond parity.

## Capabilities

### New Capabilities

- `android-phone-core-screens`: Parity behavior for Library, Search, and Title detail on the Android phone client versus the Watchily PWA.

### Modified Capabilities

- (none)

## Impact

- `apps/android` UI + ViewModels for library/search/title; possibly additive API fields only if required (propose first).
- Depends on completed `android-phone-theme-tokens`.
