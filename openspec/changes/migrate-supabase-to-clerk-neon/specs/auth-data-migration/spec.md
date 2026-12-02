## Purpose

Defines the one-time migration of Watchily Auth users and Postgres data from Supabase into Clerk and Neon with stable identity remapping.

## ADDED Requirements

### Requirement: Migrate Auth users into Clerk
Existing Supabase Auth users MUST be imported into Clerk (email identities; password digests when exportable; OAuth users without requiring a password reset when Clerk linking by email is configured).

#### Scenario: Password user can sign in after migration
- **WHEN** a migrated email/password user signs in via Clerk with their previous password (if hash import succeeded)
- **THEN** Clerk authenticates them without forcing an immediate password reset solely due to the platform move

#### Scenario: OAuth user can sign in after migration
- **WHEN** a migrated Google (or other OAuth) user signs in with the same provider and email
- **THEN** they land on the same logical account that owns their migrated library data

### Requirement: Remap foreign keys to Clerk ids
All user-owned rows MUST be rewritten so ownership columns reference Clerk user ids. A durable mapping from old Supabase UUID → new Clerk user id MUST be used during migration.

#### Scenario: Lists follow the user
- **WHEN** migration completes and the user signs in with Clerk
- **THEN** their previous lists, likes, providers, statuses, and push subscriptions are associated with their Clerk id

### Requirement: Migrate table data to Neon
Application table data MUST be copied to Neon with integrity checks (row counts / spot checks) before Supabase is removed from the web runtime.

#### Scenario: Cutover verification
- **WHEN** operators run post-migration verification
- **THEN** Neon row counts for critical tables match the source export within the agreed tolerance and spot-checked users see correct library content

### Requirement: Rollback window
Until verification succeeds, Supabase MUST remain available as a rollback target for production web traffic.

#### Scenario: Abort cutover
- **WHEN** post-cutover verification fails critically
- **THEN** production web can be pointed back to the pre-cutover Supabase configuration without irreversible Clerk-only data loss for that window
