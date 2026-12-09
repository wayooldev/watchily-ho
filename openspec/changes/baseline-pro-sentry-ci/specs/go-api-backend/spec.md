## ADDED Requirements

### Requirement: Redis-backed rate limiting on expensive title routes
The API SHALL rate-limit authenticated `GET /api/titles/search` and `GET /api/titles/popular` using the configured VPS Redis when available. When Redis is unset or unreachable, the API MUST degrade open (allow the request) rather than fail the call. Clerk webhook and pairing exchange flows MUST NOT be blocked by these search rate limits.

#### Scenario: Search exceeds limit with Redis
- **WHEN** a client exceeds the configured search rate limit for its subject while Redis is available
- **THEN** the API responds with HTTP 429 and does not call the upstream streaming search for that excess request

#### Scenario: Redis unavailable
- **WHEN** Redis is unset or errors during rate-limit check
- **THEN** the search handler proceeds normally

### Requirement: CORS allowlist for browser origins
The API MUST apply a configured CORS origin allowlist (including production `https://watchily.wayool.com` and local Vite origin by default) and MUST allow `Authorization` and `Content-Type` headers so Clerk bearer sessions work from the web origin.

#### Scenario: Allowed web origin with bearer auth
- **WHEN** a browser on an allowlisted origin sends a preflight or request with `Authorization`
- **THEN** CORS headers permit the origin and the Authorization header

#### Scenario: Disallowed origin
- **WHEN** a request arrives with an Origin not in the allowlist
- **THEN** the API does not emit `Access-Control-Allow-Origin` for that origin
