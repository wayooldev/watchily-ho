## Purpose

Defines how the Watchily Android phone app applies brand design tokens (colors, type, shape, spacing) so the UI matches the PWA’s dark-first visual identity through Material 3.

## ADDED Requirements

### Requirement: Theme tokens mirror the web brand
The Android phone app MUST expose light and dark Material 3 color schemes, typography, shapes, and a spacing scale derived from the web app’s CSS theme (`src/app/globals.css`) and root layout fonts, without inventing a separate brand palette.

#### Scenario: Dark scheme matches PWA product look
- **WHEN** the app renders with the dark color scheme
- **THEN** primary, background, surface, error, and accent (tertiary/amber) colors MUST align with the web `.dark` tokens and body atmosphere colors used by the PWA

#### Scenario: Light scheme available for system light / previews
- **WHEN** the app renders with the light color scheme
- **THEN** colors MUST align with the web `:root` tokens even if the PWA currently forces dark mode

### Requirement: No hardcoded visual literals outside the theme package
Compose UI outside `ui/theme/` MUST NOT use raw `Color(0x…)`, ad-hoc `TextStyle(...)`, or literal spacing/font-size values that belong in the theme; it MUST use `MaterialTheme` and the theme spacing object (plus theme-defined extended brand colors for providers/scores when needed).

#### Scenario: Screen uses theme APIs
- **WHEN** a screen or component under `:app` styles text, color, shape, or padding
- **THEN** it MUST obtain those values from the theme package rather than inline hex/dp/sp literals

### Requirement: Dynamic color off by default
The theme entry point MUST accept a `dynamicColor` parameter that defaults to false so Android 12+ wallpaper colors do not override brand colors unless explicitly enabled.

#### Scenario: Default theme preserves brand
- **WHEN** the app starts with default theme parameters
- **THEN** Material dynamic color MUST NOT replace the Watchily brand schemes

### Requirement: Edge-to-edge and previews
The app MUST keep edge-to-edge enabled and apply system bar insets so content is not obscured, and each primary screen MUST provide Compose `@Preview` in light and dark.

#### Scenario: Insets respected
- **WHEN** the signed-in shell or welcome screen draws under system bars
- **THEN** interactive content MUST remain within safe drawing insets

#### Scenario: Dual previews
- **WHEN** a developer opens a primary screen file in Android Studio
- **THEN** light and dark `@Preview` composables MUST be present for that screen
