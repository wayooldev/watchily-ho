## Purpose

Defines how operators judge Watchily health: written SLOs, public health URLs, an external uptime checklist, Sentry email alerts, and smoke probes that never stress production.

## ADDED Requirements

### Requirement: Operators have written service level objectives
The repository SHALL document Watchily service level objectives in `docs/OPS.md`, including API health availability of 99.5% of external checks over a rolling 30 days, API health p95 latency under 800 ms at the external checker, and web homepage availability of 99.5% over the same window.

#### Scenario: SLO targets are published
- **WHEN** an operator opens the ops document
- **THEN** it states the API health availability target, the API health latency target, and the web homepage availability target

### Requirement: Health probe URLs are explicit
The ops document SHALL list both local and production URLs for `GET /healthz` and `GET /api/healthz`, and SHALL state that both return HTTP 200 with JSON `ok: true` when the API process is up.

#### Scenario: Production and local health URLs
- **WHEN** an operator looks up where to probe the API
- **THEN** the ops document lists `http://127.0.0.1:8080/healthz`, `http://127.0.0.1:8080/api/healthz`, `https://api.watchily.wayool.com/healthz`, and `https://api.watchily.wayool.com/api/healthz`

### Requirement: Uptime checks stay on an existing external checker
The ops document SHALL include a checklist for an external uptime checker covering the two production health URLs and `https://watchily.wayool.com/`. The checklist MUST tell the operator to use a checker they already have and MUST NOT require creating a new monitoring organization or account.

#### Scenario: External monitor targets
- **WHEN** an operator follows the uptime checklist
- **THEN** the documented targets are the production health endpoints and the web homepage, checked on an existing account, and search, webhook, and pairing routes are excluded

### Requirement: Sentry email alerts are a checklist on the current org
The ops document SHALL include a checklist for email alerts on new production issues in the existing Sentry organization used by Watchily. The checklist MUST NOT instruct anyone to create a new Sentry organization, and it MUST NOT require changes to Sentry SDK initialization.

#### Scenario: Alert checklist uses the current Sentry org
- **WHEN** an operator sets up issue notification
- **THEN** the checklist points at email alerts for new production issues in the existing Sentry organization and leaves SDK setup unchanged

### Requirement: Smoke probes never stress production
Smoke scripts SHALL default to the local API, SHALL use one virtual user and one iteration, and SHALL call only health plus other safe read-only routes. A production host MUST be refused unless an explicit single-shot override is set. The scripts MUST NOT call search, popular, webhook, pairing, or any mutating route.

#### Scenario: Default run stays local and tiny
- **WHEN** an operator runs the smoke scripts with no override
- **THEN** they target the local API with a single iteration and do not send write requests

#### Scenario: Production host without override
- **WHEN** the base URL is a Watchily production host and the explicit smoke override is absent
- **THEN** the script fails before issuing requests

#### Scenario: Safe route smoke
- **WHEN** the route smoke runs against an API
- **THEN** it checks both health endpoints, the public OpenAPI document, and one unauthenticated user-scoped read that does not mutate data
