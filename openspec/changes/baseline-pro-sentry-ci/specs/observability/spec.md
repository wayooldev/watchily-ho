## Purpose

Makes FE and API failures diagnosable in Sentry when configured, without requiring a DSN for local boot and without shipping secrets, tokens, or request bodies to the monitoring provider.

## ADDED Requirements

### Requirement: Capture application failures when Sentry is configured
The system SHALL report unhandled frontend errors and Go API panics/unhandled server errors to Sentry when a Sentry DSN is configured for that runtime.

#### Scenario: Configured Sentry receives an application error
- **WHEN** an unhandled application error occurs in a deployment with a Sentry DSN
- **THEN** the system reports a diagnosable event with environment context

#### Scenario: Sentry is not configured
- **WHEN** Sentry DSN credentials are absent or placeholder
- **THEN** the web app and Go API continue serving without a monitoring initialization failure

### Requirement: Protect sensitive event data
The system MUST exclude request bodies, cookies, Authorization headers, and sensitive query parameters (tokens, credentials, codes) from Sentry events on both FE and API.

#### Scenario: Authenticated API request fails
- **WHEN** an authenticated API request produces a captured error
- **THEN** the corresponding Sentry event MUST NOT contain the Authorization header, cookies, or raw request body

#### Scenario: URL with token query is observed
- **WHEN** an error occurs on a URL that includes a token or similar secret query parameter
- **THEN** the event MUST NOT contain the raw secret value in the URL or query string

### Requirement: Keep monitoring non-blocking
The system SHALL treat failure to send an observability event as non-fatal to the user request.

#### Scenario: Sentry transport is unavailable
- **WHEN** Sentry cannot accept or send an event
- **THEN** the underlying Watchily response MUST follow its normal success or error behavior
