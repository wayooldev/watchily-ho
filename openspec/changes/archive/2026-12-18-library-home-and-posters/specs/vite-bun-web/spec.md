## ADDED Requirements

### Requirement: PWA start URL is My Library
The installable web app manifest MUST set `start_url` to `/library`. Manifest shortcuts MAY keep Search and Library; they MUST NOT designate Popular as the primary launch destination.

#### Scenario: Manifest start URL
- **WHEN** the production `manifest.webmanifest` is inspected
- **THEN** `start_url` is `/library`

### Requirement: Title tiles show posters when API provides them
When a title payload includes a poster URL that begins with `http`, the web UI MUST render that image on library and search/discovery tiles (not a perpetual skeleton and not initials-only while a valid poster URL is present).

#### Scenario: Hydrated library tile
- **WHEN** library boot or enrich returns a title with `poster` starting with `http`
- **THEN** the corresponding tile displays that poster image

#### Scenario: Discovery tile with poster
- **WHEN** empty-search popular results include titles with `poster` starting with `http`
- **THEN** those tiles display the posters
