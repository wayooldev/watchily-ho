## Purpose

Defines a unified CI quality gate for the Watchily monorepo so frontend and Go changes share one workflow that includes vulnerability scanning.

## ADDED Requirements

### Requirement: Unified CI runs frontend and Go checks
The repository MUST provide a CI workflow that runs frontend lint, typecheck (or equivalent compile-time check), unit tests, and production build, plus Go unit tests, on pull requests and pushes to mainline branches.

#### Scenario: Pull request triggers unified CI
- **WHEN** a pull request targeting main is opened or updated
- **THEN** the unified CI workflow runs frontend checks and `go test` for `apps/api`

### Requirement: govulncheck fails the Go quality gate
The unified CI workflow MUST run `govulncheck` against the Go API module and MUST fail the job when vulnerabilities are reported (unless an explicitly documented allowlist exists for a known false positive).

#### Scenario: Known vulnerable dependency
- **WHEN** govulncheck reports a vulnerability in the API module dependencies
- **THEN** the CI job fails

#### Scenario: Clean dependency graph
- **WHEN** govulncheck finds no vulnerabilities
- **THEN** the vulnerability step passes
