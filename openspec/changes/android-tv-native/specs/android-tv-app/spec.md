## Purpose

Native Android TV / Google TV / Fire TV client for Watchily: 10-foot Compose UI, authenticated product flow parity with web TV, and store-ready packaging in the monorepo.

## ADDED Requirements

### Requirement: Monorepo Android TV application
The system SHALL provide a Kotlin Android TV application under `apps/android-tv` (applicationId distinct from phone, e.g. `com.watchily.tv`) that builds with Gradle, targets leanback / TV form factors (Android TV, Google TV, Fire TV), and depends on shared phone modules for network, auth token abstraction, and API models rather than duplicating them.

#### Scenario: Project location
- **WHEN** a developer clones the Watchily monorepo after this change ships
- **THEN** the TV app exists under `apps/android-tv` with a README covering build, sideload install, and store publish

#### Scenario: Shared core reuse
- **WHEN** the TV app calls Watchily authenticated APIs
- **THEN** it uses the shared network/model/auth modules from `apps/android` (or extracted `:core:*`) with a TV-supplied token provider

### Requirement: Signed-out entry matches web TV
When the user has no valid session, the app MUST present pairing / sign-in and MUST NOT expose anonymous library, personalized lists, or authenticated home browsing.

#### Scenario: Cold start without session
- **WHEN** the user launches the app without a stored session
- **THEN** they land on pairing / sign-in (not library)

### Requirement: Signed-in entry is library home
When the user has a valid session, the app MUST open the authenticated library (or equivalent authenticated home matching web TV), with navigation to Home/Popular, Library, Search, Settings, and title detail.

#### Scenario: Cold start with session
- **WHEN** the user launches the app with a valid session
- **THEN** they land on library (authenticated home) without being forced through pairing again

### Requirement: Remote-first navigation
All primary screens MUST be usable with a D-pad / TV remote (focus order, rows, and oversized targets). Touch-first layouts MUST NOT be the primary interaction model.

#### Scenario: Move focus across a title row
- **WHEN** the user presses Left/Right on a focused title card in a row
- **THEN** focus moves to the adjacent card and the UI remains fully operable without touch

### Requirement: Core screens
The app MUST implement Home/Popular discovery, Library (user lists), Search, Title detail (metadata + availability for the user’s region/providers), and Settings (at least country/region and streaming providers), calling existing Watchily API contracts with the user’s auth token.

#### Scenario: Search returns titles
- **WHEN** a signed-in user submits a search query
- **THEN** the app shows results from the Watchily titles search API for that query

#### Scenario: Settings persists country and providers
- **WHEN** a signed-in user changes country and selected providers in Settings and saves
- **THEN** subsequent title availability and filtering use those preferences via the profile/providers APIs

### Requirement: Localization
UI strings MUST support Spanish and English consistent with the web product’s locales.

#### Scenario: Spanish UI
- **WHEN** the device or in-app locale is Spanish
- **THEN** chrome strings (nav, settings, errors, pairing copy) appear in Spanish

### Requirement: Distribution documented
The project MUST document sideload install for QA and, when submitting to stores, how to build Google Play (Android TV / Google TV) and Amazon Appstore (Fire TV) packages (flavors if needed).

#### Scenario: Sideload QA
- **WHEN** a developer follows the README install steps
- **THEN** they can install a debug/release APK on an emulator or device for QA before store submission

### Requirement: UI is not a phone clone
The TV UI MUST use 10-foot / focus-first patterns and MUST NOT adopt phone bottom navigation or dense Material 3 phone layouts as the primary chrome.

#### Scenario: Navigation chrome
- **WHEN** a signed-in user uses top-level navigation
- **THEN** destinations match web TV product areas and are operable with D-pad focus, not phone-style bottom tabs as the primary pattern
