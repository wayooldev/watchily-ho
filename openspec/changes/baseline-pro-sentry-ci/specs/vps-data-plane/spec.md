## ADDED Requirements

### Requirement: Search rate limits use VPS Redis only
When the Go API applies rate limiting for title search/popular in production, it MUST use the Watchily Redis URL on the VPS and MUST NOT call Upstash REST APIs for that duty.

#### Scenario: Production rate limit path
- **WHEN** Redis-backed search rate limiting is active in production
- **THEN** counters are stored via the configured `REDIS_URL` on the VPS data plane
