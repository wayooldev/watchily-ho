## MODIFIED Requirements

### Requirement: Bun is the frontend toolchain
The web package MUST use Bun 1.5.0 for dependency install and for the primary `dev`, `build`, typecheck, lint, format, and unit-test commands, with a committed Bun lockfile. The `typecheck`, `lint`, and `test` scripts MUST invoke `bun check`, `bun lint`, and `bun test`. Typecheck, lint, format, and unit tests MUST use Bun's built-in tools. The production bundle MUST still be produced by Vite and MUST remain deployable to Vercel as static assets.

#### Scenario: Production build via Bun
- **WHEN** CI or a developer runs the web production build script
- **THEN** the command runs under Bun 1.5.0 and produces static assets deployable to Vercel

#### Scenario: Frontend quality scripts use Bun built-in tools
- **WHEN** a developer or CI runs the web typecheck, lint, format, or unit-test command
- **THEN** the command runs under Bun 1.5.0 using the built-in checker, linter, formatter, or test runner
