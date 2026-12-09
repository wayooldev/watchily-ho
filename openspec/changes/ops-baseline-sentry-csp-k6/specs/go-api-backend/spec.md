## ADDED Requirements

### Requirement: Public health probes for uptime and smoke
The API MUST expose unauthenticated `GET /healthz` and `GET /api/healthz`. Both MUST return HTTP 200 and a JSON body with `ok` true and `service` equal to `watchily-api` when the process is serving, without requiring an Authorization header and without writing user data.

#### Scenario: Root health probe
- **WHEN** a client calls `GET /healthz` with no credentials
- **THEN** the API returns HTTP 200 and JSON `ok: true` with `service` `watchily-api`

#### Scenario: API-prefixed health probe
- **WHEN** a client calls `GET /api/healthz` with no credentials
- **THEN** the API returns HTTP 200 and JSON `ok: true` with `service` `watchily-api`
