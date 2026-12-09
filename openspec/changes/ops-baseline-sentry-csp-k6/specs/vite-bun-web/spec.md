## ADDED Requirements

### Requirement: Web responses send a Watchily content security policy
The production web app SHALL send a Content-Security-Policy on document responses. The policy MUST allow the app origin, Clerk (including Cloudflare challenges used by Clerk), Sentry ingest, PostHog, and `https://api.watchily.wayool.com`, plus local API origins `http://127.0.0.1:8080` and `http://localhost:8080`. It MUST also allow the Google Fonts stylesheet and font hosts already used by the web and TV HTML shells. It MUST set `object-src 'none'` and `frame-ancestors 'none'`.

#### Scenario: Policy names Watchily dependencies
- **WHEN** a production document response is served
- **THEN** Content-Security-Policy allows `https://api.watchily.wayool.com`, Clerk, Sentry ingest, PostHog, and the Google Fonts hosts used by the shells, and it blocks object embedding and framing

### Requirement: Web responses send baseline security headers
The production web app SHALL send `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, a strict referrer policy, a restrictive permissions policy, and `Strict-Transport-Security` on document responses.

#### Scenario: Companion headers are present
- **WHEN** a production document response is served
- **THEN** the response includes nosniff, frame denial, a referrer policy, a permissions policy, and HSTS

### Requirement: Existing web rewrites stay in place
Adding security headers MUST NOT remove the `/api` rewrite to `https://api.watchily.wayool.com` or the `/tv` rewrite to the TV HTML entry.

#### Scenario: API and TV rewrites remain
- **WHEN** the web platform config is read after the header change
- **THEN** `/api` still rewrites to the Watchily API host and `/tv` still serves the TV entry
