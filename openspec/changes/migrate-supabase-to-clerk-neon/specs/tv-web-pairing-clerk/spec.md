## Purpose

Defines second-screen pairing for existing web TV surfaces so a TV browser session can be established with Clerk Sign-in Tokens instead of Supabase refresh tokens.

## ADDED Requirements

### Requirement: Pairing code flow remains available on web TV
The existing TV pairing UX (code display + claim from an authenticated phone/web session) MUST continue to work after the Clerk migration for web-hosted TV routes.

#### Scenario: Successful pair
- **WHEN** a TV starts pairing and an authenticated web user claims the code
- **THEN** the TV session becomes signed-in as that user without entering a password on the TV

### Requirement: Exchange uses Clerk Sign-in Tokens
Pairing MUST NOT store or exchange Supabase refresh tokens. The claim step MUST mint a short-lived Clerk Sign-in Token; the TV exchange step MUST redeem it into a Clerk session (ticket strategy).

#### Scenario: Token expiry
- **WHEN** a pairing code or Sign-in Token expires before exchange
- **THEN** the TV receives a clear failure and must start a new pairing attempt

### Requirement: Native TV apps out of scope
Android TV and JS TV native shells are NOT required to ship in this change; their custom auth MUST follow the same pairing + Sign-in Token strategy documented in `docs/auth-and-clients.md` in later specs.

#### Scenario: Documentation pointer
- **WHEN** a future Android TV or JS TV spec starts
- **THEN** it MUST reuse the pairing + Sign-in Token backend contract established here (or an explicitly versioned successor)
