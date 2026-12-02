## Purpose

Defines how Watchily stores and queries application data on Neon Postgres through Drizzle, scoped to the authenticated Clerk user on the server.

## ADDED Requirements

### Requirement: Application data lives on Neon
All former Supabase `public` application tables used by Watchily (profiles, lists, list_items, likes, user_providers, user_title_statuses, pairing_codes, push_subscriptions, and related caches) MUST be available on Neon after cutover.

#### Scenario: Library data after cutover
- **WHEN** a signed-in web user opens My Library
- **THEN** lists, likes, and statuses are read from Neon for that user’s Clerk id

### Requirement: Server-scoped queries by Clerk user id
API routes and server components MUST authorize data access by comparing the Clerk session user id to row ownership columns. User-owned rows MUST use text Clerk ids (not Supabase UUIDs).

#### Scenario: User cannot read another user’s lists
- **WHEN** an authenticated user requests list data
- **THEN** only rows owned by their Clerk user id are returned

### Requirement: Trusted server jobs use elevated DB access
Background jobs (e.g. Inngest, push send) MUST use a server-only database connection with privileges sufficient to perform trusted operations, without exposing those credentials to the browser.

#### Scenario: Watchlist job updates data
- **WHEN** a trusted server job needs to read or write user library data
- **THEN** it connects with the server database URL and does not rely on a browser session

### Requirement: Schema documentation stays current
After schema cutover, `docs/schema.md` MUST describe Neon tables and Clerk user id keys (no `auth.users` FK dependency).

#### Scenario: Docs reflect Neon
- **WHEN** the migration is complete
- **THEN** `docs/schema.md` documents Clerk text user ids and Neon as the database
