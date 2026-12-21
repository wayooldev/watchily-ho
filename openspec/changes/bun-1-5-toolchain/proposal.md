## Why

The machine already runs Bun 1.5.0, and the repo still pins 1.4.5 in `packageManager`, GitHub Actions, and `engines`. Bun 1.5 ships the type checker, linter, formatter, and Vitest-compatible test runner the frontend currently gets from `tsc`, oxlint, Prettier, and Vitest. Those tools have to be the same on a developer machine and in CI, and Vercel can run Bun 1.5 for install and the static web build.

## What Changes

- Pin Bun **1.5.0** everywhere the JS toolchain runs: root `packageManager`, `apps/web` `engines.bun`, and the CI, e2e, and Lighthouse workflows.
- Make Bun 1.5.0 the Vercel install and build runtime for `apps/web`. The current production deploy still installs with Bun 1.4.4. Pin both `installCommand` and `buildCommand` through `scripts/vercel-bun.sh` so the Vercel build uses the same binary as local and CI. This app is a static Vite deploy, so `bunVersion` for Functions stays unused.
- Switch local scripts and CI frontend gates to the Bun 1.5 toolchain:
  - typecheck: `bun check` (keep the `typescript` package for the editor language server)
  - lint: `bun lint`, reading the existing `apps/web/.oxlintrc.json` and keeping the current warning set
  - unit tests: `bun test`, keeping `from "vitest"` imports; point the runner at the tsconfig that declares `@/*`
  - format: `bun fmt`, reading the existing `.prettierrc`; lint-staged and the format check use `bun fmt`
- Keep Vite as the bundler (`vite` / `vite build`) and keep Playwright for e2e.
- Update docs that still say `bun test` while the script runs Vitest, plus README and workspace rules that name the Bun pin.
- **BREAKING** for contributors: local Bun older than 1.5.0 fails `engines` / the pinned toolchain. Product UI, API, and auth stay the same.

Out of scope: `bun compile`, `Bun.serve` HTTP/2, rewriting the Go API, `bun lint --type-aware`, and replacing Vite.

## Capabilities

### New Capabilities

- `bun-toolchain`: Bun 1.5.0 is the pinned JS runtime for local work, CI, and the Vercel web build. Local and CI typecheck, lint, unit test, and format run through `bun check`, `bun lint`, `bun test`, and `bun fmt`.

### Modified Capabilities

- `vite-bun-web`: The Bun frontend toolchain requirement moves from “scripts run under Bun” to Bun 1.5.0 plus the built-in check, lint, test, and format commands, with Vite still producing the Vercel static build.

## Impact

- Pins and workflows: `package.json`, `apps/web/package.json`, `.github/workflows/ci.yml`, `e2e.yml`, `lighthouse.yml`, and `apps/web/vercel.json` install/build commands pinned to Bun 1.5.0.
- Scripts: `apps/web` keeps `typecheck`, `lint`, `test`, and `build`, with bodies `bun check`, `bun lint`, `bun test`, and `bun check && vite build`. Root and CI keep calling those scripts. No `check` or `fmt` script is added, so `bun check` and `bun fmt` stay the built-in commands.
- Dev dependencies that the new commands replace as runners: `oxlint`, `vitest`, and Prettier as the lint-staged formatter. `typescript` stays.
- Config: `bun test` needs the `@/*` paths on `apps/web/tsconfig.json`, because the solution-style file is the one Bun loads and it does not follow `tsconfig.app.json`. `bun fmt` may rewrite a few files Prettier 3.8.4 currently leaves wrapped.
- Docs: `README.md`, `docs/auth-and-clients.md`, and `.cursor/rules/watchily-context.mdc` for the 1.5.0 pin and the new commands.
- No API, schema, Clerk, or Android/TV runtime change. Go CI jobs stay on the Go toolchain.
