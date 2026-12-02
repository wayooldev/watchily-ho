# vps-data-plane Specification

## Purpose
Defines VPS Postgres and dedicated Redis as the canonical Watchily data plane after leaving Neon/Upstash for production.

## Requirements

### Requirement: VPS Postgres is canonical
After cutover, the Go API MUST read and write application data exclusively from the Hetzner `watchily` Postgres database (not Neon) for profiles, lists, list_items, likes, providers, statuses, pairing_codes, push subscriptions, and availability cache.

#### Scenario: Library write lands on VPS
- **WHEN** a signed-in user creates a list via the API after cutover
- **THEN** the new row is visible in the VPS `watchily` database and not required to exist on Neon

### Requirement: Pre-cutover data integrity
Before cutover, operators MUST verify VPS tables contain the migrated Clerk-mapped dataset (or perform a final sync from Neon) including profiles and list membership counts matching the source of truth.

#### Scenario: Row-count gate
- **WHEN** cutover checklist runs
- **THEN** critical table counts on VPS match the pre-cutover source within the agreed tolerance (zero unexpected empty core tables)

### Requirement: Dedicated Redis on VPS
Production MUST use a Watchily-owned Redis instance on the VPS for rate limiting, short-lived pairing state as designed, cache, and job queues, and MUST NOT require Upstash for those duties after cutover.

#### Scenario: Rate limit without Upstash
- **WHEN** the API applies rate limiting in production
- **THEN** it uses the VPS Redis configuration and does not call Upstash REST APIs

### Requirement: Secrets and env split
Frontend Vercel env MUST only hold publishable client config; database URLs, Clerk secret, webhook secrets, Redis URL, provider API keys, and VAPID private material MUST live on the VPS Go service environment.

#### Scenario: No DATABASE_URL on Vercel frontend
- **WHEN** production Vercel env for the Vite app is audited
- **THEN** it has no Postgres connection string and points API traffic at the Go host (directly or via rewrite)
