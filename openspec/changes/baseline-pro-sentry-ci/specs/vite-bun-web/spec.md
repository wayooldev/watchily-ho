## ADDED Requirements

### Requirement: Optional browser Sentry on the Vite app
The Vite web app SHALL initialize browser error monitoring when a public Sentry DSN env var is present, and MUST boot normally when the DSN is absent.

#### Scenario: DSN configured
- **WHEN** `VITE_SENTRY_DSN` is set to a non-placeholder value
- **THEN** the web app initializes browser Sentry before rendering the root UI

#### Scenario: DSN absent
- **WHEN** `VITE_SENTRY_DSN` is unset
- **THEN** the web app still loads Clerk and the SPA shell without monitoring errors
