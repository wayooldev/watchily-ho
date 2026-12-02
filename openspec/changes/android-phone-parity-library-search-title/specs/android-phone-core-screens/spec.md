## Purpose

Defines observable parity for the Android phone Library, Search, and Title detail experiences relative to the Watchily PWA, including Watch now launch behavior.

## ADDED Requirements

### Requirement: Library lists and filters match PWA capabilities
The Library screen MUST let a signed-in user view their lists, create lists, reorder lists/titles when custom sort is active, filter by status/type/providers, and open title and list detail — covering loading, empty, and error states.

#### Scenario: Empty library
- **WHEN** the user has no lists or all lists are empty after filters
- **THEN** the app MUST show an empty state message (not a blank screen)

#### Scenario: Filter panel
- **WHEN** the user opens library filters
- **THEN** sort, status, type, and provider filters MUST be available consistent with the PWA library filter capabilities

### Requirement: Search returns popular and query results
The Search screen MUST show popular titles when the query is blank and search results when the user types, with movie/series filters and loading/empty/error states.

#### Scenario: Popular default
- **WHEN** Search opens with an empty query
- **THEN** popular titles MUST load into the grid

### Requirement: Title detail and Watch now
Title detail MUST show metadata, scores when available, library actions (like, watch status, lists), and Watch now buttons that open provider Android deep links or web URLs.

#### Scenario: Watch now
- **WHEN** the user taps a provider Watch now action with a resolvable URL
- **THEN** the system MUST launch an intent to open that URL (native app preferred when the API provides an Android URL)
