## ADDED Requirements

### Requirement: Library membership titles stay visible after enrich
Titles the user has saved in My Library or a list MUST remain visible after metadata/source enrichment completes. Platform chips MAY trim which provider badges are emphasized, but MUST NOT remove a membership title solely because its sources do not match the active platform filter.

#### Scenario: Enrich does not hide a saved title
- **WHEN** a library title receives sources that do not match the active platform chips
- **THEN** the title tile remains on My Library until the user removes it from their lists

### Requirement: Post-auth entry points open My Library
After sign-in, sign-up, Clerk modal completion, settings onboarding save, and PWA launch, the product MUST land the user on `/library` (not `/popular` or a standalone Inicio page). Discovery of popular titles remains on `/search` with an empty query.

#### Scenario: Sign-in completes
- **WHEN** a user finishes Clerk sign-in from `/sign-in`, `/sign-up`, the home embed, or a SignInButton modal
- **THEN** they are redirected to `/library`

#### Scenario: Onboarding settings save
- **WHEN** a signed-in user with no providers saves settings for the first time
- **THEN** they are navigated to `/library`

#### Scenario: Installed PWA opens
- **WHEN** a user opens the installed web app via the PWA start URL
- **THEN** the start URL is `/library` (or an equivalent that resolves to My Library for authenticated sessions)

## MODIFIED Requirements

### Requirement: Search merges popular discovery
The Search page SHALL show an infinite popular titles grid when the query is empty, and search results when a query is present. The system SHALL redirect `/popular` to `/search`. The product MUST NOT expose a standalone Popular or “Inicio” page as a primary destination.

#### Scenario: Empty search
- **WHEN** an authenticated user opens `/search` with no query
- **THEN** popular titles load with infinite scroll

#### Scenario: Popular URL
- **WHEN** a user navigates to `/popular`
- **THEN** they are redirected to `/search`

#### Scenario: No standalone Inicio route
- **WHEN** a signed-in user looks for a Popular or Inicio home
- **THEN** no primary navigation or post-auth redirect sends them to a dedicated Popular page other than Search’s empty state
