# go-api-backend Specification

## Purpose
Defines the Go HTTP API on the VPS as the sole backend for Watchily web, TV, and native clients, including auth verification, domain routes, and background work.

## Requirements

### Requirement: API serves authenticated domain routes
The Go API MUST expose the existing Watchily JSON contracts under `/api` (lists, library prefs/enrich, likes, profile, providers, watch-status, titles search/popular/detail/sources, push, TV list helpers) and MUST authorize mutating and user-scoped reads via a verified Clerk user id.

#### Scenario: Signed-in list fetch
- **WHEN** a client calls `GET /api/lists` with a valid Clerk session JWT in `Authorization: Bearer`
- **THEN** the API returns that user's lists with HTTP 200

#### Scenario: Unsigned mutation rejected
- **WHEN** a client calls a mutating `/api` route without a valid Clerk session
- **THEN** the API responds 401 with an error payload and does not change data

### Requirement: Pairing endpoints remain Clerk Sign-in Token based
The API MUST implement `POST /api/auth/pair/start`, `claim`, `status`, and `exchange` such that a claimed code yields a Sign-in Token redeemable into a Clerk session on the TV client, without storing provider refresh tokens.

#### Scenario: Exchange after claim
- **WHEN** a pairing code has been claimed by a signed-in user and the TV client calls exchange with that code
- **THEN** the API returns a Clerk ticket/token suitable to establish a TV session

### Requirement: Clerk webhooks provision profiles
The API MUST accept Clerk user lifecycle webhooks (at least `user.created`) with signature verification and MUST ensure a `profiles` row exists for the Clerk user id.

#### Scenario: New user webhook
- **WHEN** Clerk sends a verified `user.created` webhook
- **THEN** a profiles row for that user id exists afterward

### Requirement: Background worker replaces Inngest jobs
The system MUST run watchlist/enrich (and equivalent) background work via a Go worker backed by Redis on the VPS, with retries, and MUST NOT require Inngest for production.

#### Scenario: Enrich job runs on VPS
- **WHEN** an enrich/refresh job is enqueued after a user library action that previously used Inngest
- **THEN** the Go worker processes it against VPS Postgres and updates cached/enriched data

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
