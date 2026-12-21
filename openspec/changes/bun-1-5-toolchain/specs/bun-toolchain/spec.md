## Purpose

Pins Bun 1.5.0 as the JavaScript toolchain for local work, CI, and the Vercel web build, and requires the built-in checker, linter, test runner, and formatter for frontend quality gates.

## ADDED Requirements

### Requirement: Bun 1.5.0 is the pinned JavaScript toolchain
Local development, GitHub Actions frontend jobs, and the Vercel web install and build MUST run Bun 1.5.0. A contributor machine on an older Bun MUST be rejected by the documented engine pin.

#### Scenario: CI uses the pinned Bun
- **WHEN** a frontend CI, e2e, or Lighthouse workflow installs Bun
- **THEN** the job runs Bun 1.5.0

#### Scenario: Vercel web build uses the pinned Bun
- **WHEN** Vercel installs dependencies and builds the web app
- **THEN** both steps run Bun 1.5.0 and the production output is still the Vite static build

#### Scenario: Older local Bun is out of range
- **WHEN** a contributor runs the web toolchain with Bun older than 1.5.0
- **THEN** the documented engine requirement rejects that version

### Requirement: Local and CI frontend gates use Bun built-in tools
Frontend typecheck, lint, unit tests, and format MUST run through Bun's built-in `check`, `lint`, `test`, and `fmt` commands on a developer machine and in CI. The editor MAY keep using the TypeScript language server. Vite MUST remain the bundler. Playwright MUST remain the e2e runner.

#### Scenario: CI frontend quality gates
- **WHEN** CI runs the frontend lint, typecheck, unit test, and build jobs
- **THEN** lint, typecheck, and unit tests use the Bun built-in commands, the build still emits the Vite static assets, and a failing gate fails the job

#### Scenario: Local scripts match CI
- **WHEN** a developer runs the documented typecheck, lint, unit test, or format command
- **THEN** that command uses the same Bun built-in tool CI uses

#### Scenario: Package scripts invoke the built-in tools
- **WHEN** a developer or CI runs the web `typecheck`, `lint`, or `test` script
- **THEN** the script runs `bun check`, `bun lint`, or `bun test`, and those built-in commands perform the gate

### Requirement: Unit tests keep the current suite green under bun test
The existing frontend unit suite MUST pass under `bun test`, including files that import from `"vitest"` and files that import through the `@/` alias.

#### Scenario: Current unit suite passes
- **WHEN** a developer or CI runs the web unit-test script
- **THEN** the current unit files pass, including `@/` imports

### Requirement: Lint keeps the current oxlint contract
`bun lint` MUST read the existing web oxlint config and MUST keep the current warning-level contract. Type-aware lint rules stay off.

#### Scenario: Current lint warnings stay warnings
- **WHEN** lint runs against the current web sources
- **THEN** the job succeeds with the existing warning set and does not enable type-aware rules

### Requirement: Format uses the repo Prettier config
`bun fmt` MUST honor the existing Prettier config. Pre-commit formatting of web TypeScript sources MUST use `bun fmt`.

#### Scenario: Pre-commit formats staged web sources
- **WHEN** a commit includes staged `apps/web` TypeScript sources
- **THEN** those files are formatted with `bun fmt` before the commit completes
