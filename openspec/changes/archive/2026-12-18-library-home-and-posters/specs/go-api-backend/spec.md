## ADDED Requirements

### Requirement: Library boot and enrich return posters when metadata exists
`GET /api/library/boot` and `POST /api/library/titles/enrich` MUST return title objects that include a `poster` string beginning with `http` whenever the availability cache or upstream providers supply poster metadata for that title id. Cache misses MUST still be enrichable so subsequent requests can paint posters.

#### Scenario: Boot with cached posters
- **WHEN** a signed-in user calls library boot and the cache holds hydrated titles for list items
- **THEN** the `titles` map entries include usable `poster` URLs

#### Scenario: Enrich fills missing posters
- **WHEN** a signed-in client posts title ids that lack posters to library enrich (fast then full as needed)
- **THEN** returned titles include posters when upstream metadata is available

### Requirement: Popular and search title payloads include posters
Title list responses from search and popular discovery endpoints MUST include a `poster` field with an `http(s)` URL when the active streaming provider returns image metadata for that title.

#### Scenario: Popular-via-search has posters
- **WHEN** an authenticated client requests popular/discovery titles and the provider returns image metadata
- **THEN** each returned title includes a usable `poster` URL for the web client
