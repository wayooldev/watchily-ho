## Purpose

Provides Clerk-based authentication for the Watchily Next.js web application, including session middleware, prebuilt sign-in UI, and profile provisioning.

## ADDED Requirements

### Requirement: Web sessions use Clerk
The web application MUST authenticate browser users via Clerk sessions. Unauthenticated users MUST be able to access public marketing/search surfaces as today; protected library/settings/list mutations MUST require a valid Clerk session.

#### Scenario: Signed-in user reaches library
- **WHEN** a user with an active Clerk session navigates to a protected library or settings page
- **THEN** the server recognizes their Clerk user id and serves personalized data

#### Scenario: Signed-out user blocked from mutations
- **WHEN** an unauthenticated request hits an API route that mutates user-owned data
- **THEN** the API responds with 401 Unauthorized

### Requirement: Prebuilt Clerk auth UI on web
The web app MUST use Clerk prebuilt sign-in and sign-up experiences for browser login (not custom email/password forms backed by Supabase).

#### Scenario: User opens login
- **WHEN** a user navigates to the web login entry point
- **THEN** they see Clerk’s prebuilt authentication UI and can complete sign-in or sign-up

### Requirement: Profile row for new Clerk users
When a new Clerk user is created, the system MUST ensure a corresponding `profiles` row exists keyed by the Clerk user id (via webhook and/or lazy creation on first authenticated request).

#### Scenario: First login creates profile
- **WHEN** a newly created Clerk user first hits an authenticated web endpoint
- **THEN** a `profiles` row exists for that Clerk user id before personalized queries run

### Requirement: No Expo auth in this change
This change MUST NOT introduce or extend Expo-based authentication clients.

#### Scenario: Scope check
- **WHEN** this change is implemented
- **THEN** no new Expo auth dependencies or `EXPO_PUBLIC_*` auth env vars are added as supported paths
