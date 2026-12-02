## Purpose

Enables Watchily Android TV (and other native TV shells) to establish a Clerk session via second-screen pairing without typing a password on the remote.

## ADDED Requirements

### Requirement: Pairing is the product sign-in path on TV
The Android TV app MUST sign users in primarily via device pairing. The TV MUST only start pairing, display the code, poll status, and exchange. Claim MUST happen on an authenticated phone or web session — the TV MUST NOT implement claim UI. Email and password entry on the TV MUST NOT be required for the default product path.

#### Scenario: Successful pair
- **WHEN** the TV starts pairing, shows a code, and an authenticated web/phone user claims that code before expiry
- **THEN** the TV obtains a Clerk session for that user and proceeds to the authenticated home

#### Scenario: No claim UI on TV
- **WHEN** a user is pairing on the TV
- **THEN** the TV does not present a claim form; instructions point to phone or web to enter the code

### Requirement: Native-usable exchange contract
Pairing exchange for native clients MUST yield credentials the TV app can persist and use as `Authorization: Bearer` against Watchily API routes (Clerk session/JWT), not only HTTP cookies intended for a browser TV shell.

#### Scenario: Exchange returns usable session material
- **WHEN** the TV completes exchange after a successful claim
- **THEN** the app can call an authenticated Watchily API endpoint successfully with the resulting token

### Requirement: Expired or invalid pairing fails clearly
The TV MUST surface a clear failure and allow starting a new pairing attempt when a code, claim, or Sign-in Token expires or is invalid.

#### Scenario: Code expired
- **WHEN** the user claims or exchanges after the pairing code or token has expired
- **THEN** the TV shows an actionable error and offers to generate a new code

### Requirement: Same Clerk pairing strategy as web TV backend
Native pairing MUST reuse the Clerk Sign-in Token pairing backend established for web TV (or an explicitly versioned successor). The app MUST NOT authenticate against Supabase Auth.

#### Scenario: No Supabase session dependency
- **WHEN** the TV completes sign-in
- **THEN** subsequent API authorization uses Clerk-issued credentials only
