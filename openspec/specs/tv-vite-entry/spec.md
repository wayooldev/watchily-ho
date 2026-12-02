# tv-vite-entry Specification

## Purpose
Defines the first-class Vite TV entry on Vercel that replaces Next TV standalone HTML while keeping pairing and visual TV chrome professional.

## Requirements

### Requirement: Dedicated TV entry
The frontend MUST provide a dedicated TV entry (or equivalent first-class TV shell) served from the Vercel origin at `/tv`, distinct from the desktop/mobile chrome, with D-pad oriented navigation.

#### Scenario: Open /tv
- **WHEN** a TV user-agent or webOS shell loads `/tv`
- **THEN** the TV shell renders (not the desktop header/footer layout) and uses shared design tokens

### Requirement: TV pairing without claim on device
Unsigned TV sessions MUST be able to start pairing, display a code, poll status, and exchange via the Go API; claim MUST remain on phone or web.

#### Scenario: TV shows pairing code
- **WHEN** an unsigned TV client starts pairing
- **THEN** a human-readable code is shown and status polling reflects claim/exchange progress

### Requirement: Next standalone HTML removed
After cutover, Watchily MUST NOT depend on Next `*-standalone` HTML route handlers for TV pages.

#### Scenario: No standalone handlers in production web
- **WHEN** production TV navigation hits library/search/lists/title/settings equivalents
- **THEN** those surfaces are served by the Vite TV entry calling the Go API, not Next standalone routes

### Requirement: TV look and feel parity
TV home and title flows MUST preserve the established TV atmosphere (dark gradients/chrome) and focus affordances expected on webOS.

#### Scenario: TV home visual QA
- **WHEN** reviewers compare pre- and post-migration TV home
- **THEN** branding, contrast, and focusable poster rows remain product-quality (not a shrunk phone UI)
