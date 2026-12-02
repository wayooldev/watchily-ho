## Purpose

Lets the Android phone act as the second screen that claims a TV or device pairing code so the TV can obtain a Clerk session via Sign-in Tokens.

## ADDED Requirements

### Requirement: Claim pairing code on phone
A signed-in phone user MUST be able to enter or submit a pairing code displayed on a TV (or web TV pairing surface) and claim it through Watchily pairing APIs.

#### Scenario: Successful claim
- **WHEN** a signed-in phone user submits a valid, unexpired pairing code
- **THEN** the app claims the code via the Watchily pair-claim API and confirms success to the user

#### Scenario: Invalid or expired code
- **WHEN** the user submits an invalid or expired pairing code
- **THEN** the app shows a clear failure and does not imply the TV is linked

### Requirement: Claim requires phone session
The app MUST require an authenticated phone session before claiming a pairing code.

#### Scenario: Claim while signed out
- **WHEN** a signed-out user attempts to open the pair-claim flow
- **THEN** the app requires sign-in before claiming

### Requirement: Does not replace TV session UI
Claiming on the phone MUST complete the server-side link for the pending device code; the phone is not required to render the TV’s post-login library.

#### Scenario: Phone after claim
- **WHEN** claim succeeds
- **THEN** the phone confirms linkage success and remains on its own navigation (TV obtains its own session via exchange/token flow)
