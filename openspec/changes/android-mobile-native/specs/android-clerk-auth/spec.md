## Purpose

Clerk-based authentication on the Android phone client, including session establishment and attaching session JWTs to Watchily API requests as Bearer tokens.

## ADDED Requirements

### Requirement: Sign in and sign up via Clerk on device
The phone app MUST authenticate users with Clerk on the device (sign-in and sign-up). The app MUST NOT use Supabase Auth or Expo auth SDKs.

#### Scenario: Successful sign-in
- **WHEN** the user completes Clerk sign-in with valid credentials or an enabled OAuth provider
- **THEN** the app establishes a Clerk session and treats the user as signed in

#### Scenario: Sign-out
- **WHEN** the signed-in user signs out
- **THEN** the Clerk session ends and subsequent API calls omit a valid user Bearer token

### Requirement: Bearer token on authenticated API calls
For authenticated Watchily API requests, the app MUST send `Authorization: Bearer <session_jwt>` using a token obtained from the Clerk session.

#### Scenario: Authenticated request
- **WHEN** a signed-in user triggers a call to a protected Watchily API
- **THEN** the request includes a Bearer token from the current Clerk session

#### Scenario: Signed-out request to protected data
- **WHEN** there is no active session and the app requests personalized data
- **THEN** the app does not present that data as an authenticated library (and protected mutations fail closed)

### Requirement: Same identity as web
A user authenticated on the phone with Clerk MUST be the same Clerk user identity used by the web app for API authorization (same `user_…` subject consumed by the server).

#### Scenario: Cross-surface identity
- **WHEN** the same person signs in on web and on phone with the same Clerk account
- **THEN** both surfaces authorize against the same Clerk user id on Watchily APIs
