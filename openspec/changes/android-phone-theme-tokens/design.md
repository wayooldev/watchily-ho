## Context

See proposal.md — Why. Today `:app` has a single `BingelyTheme.kt` with approximate dark colors and widespread `BingelyColors` / `dp` literals. Web tokens live in `src/app/globals.css` (`@theme`, `:root`, `.dark`) and fonts in `src/app/layout.tsx` (Geist). Partial theme files (`Color.kt`, `Type.kt`, `Shape.kt`, `Spacing.kt`) already exist from an interrupted apply.

## Goals / Non-Goals

**Goals:**
- Split theme into Color / Type / Shape / Spacing / Theme; wire `WatchilyTheme`.
- Replace all non-theme hardcodes in `:app` UI.
- Dynamic color param default false; edge-to-edge insets; light/dark previews.
- Green `assembleDebug`, `lintDebug`, `testDebugUnitTest`.

**Non-Goals:**
- Redesigning screen structure or navigation.
- Vendoring Geist as a Gradle dependency (optional TTF under `res/font` later; SansSerif stand-in is OK for this change).
- Full atmospheric multi-radial glow parity on every screen (welcome/shell may use atmosphere brushes from theme colors).
- Backend or API changes.

## Decisions

1. **Source of truth:** `globals.css` + body hex (`#05070d`, `#0b1120`) over pure OKLCH `--background` for dark product look.
2. **Naming:** `WatchilyTheme` / `WatchilyColors` replace `BingelyTheme` / `BingelyColors`.
3. **Accent mapping:** web amber `--accent` → M3 `tertiary`; blue `--primary` → `primary` in dark.
4. **Extended palette:** provider brands, IMDb/RT, status green stay on `WatchilyColors` in `ui/theme/` (allowed; not M3 core roles).
5. **Dynamic color:** `WatchilyTheme(dynamicColor: Boolean = false)`.
6. **Spacing object:** `WatchilySpacing` for all former literal `dp` used for padding/gaps/sizes.

## Risks / Trade-offs

- [Geist not bundled] → Document gap vs PWA; SansSerif until fonts vendored.
- [Light rarely used on web] → Still ship light scheme for previews/system.
- [Large touch surface of screens] → Mechanical token swap only; no layout redesign.
