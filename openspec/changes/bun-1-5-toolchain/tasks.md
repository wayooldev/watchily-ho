## 1. Pin Bun 1.5.0

- [x] 1.1 Set root `packageManager` to `bun@1.5.0` and `apps/web` `engines.bun` to `>=1.5.0`, and verify both files show the new pin
- [x] 1.2 Set `bun-version: "1.5.0"` in `.github/workflows/ci.yml`, `e2e.yml`, and `lighthouse.yml`, and verify those three workflows no longer name 1.4.5
- [x] 1.3 Pin `apps/web/vercel.json` `installCommand` and `buildCommand` to `scripts/vercel-bun.sh` for Bun 1.5.0, and verify both commands name that helper

## 2. Built-in check, lint, and test

- [x] 2.1 Point `apps/web` `typecheck` and `build` at `bun check`, keep Vite as the bundler, and verify `bun run --cwd apps/web typecheck` exits 0 and a bare `bun check` in `apps/web` still typechecks
- [x] 2.2 Point `apps/web` `lint` at `bun lint` and verify `bun run --cwd apps/web lint` and `bun lint` from `apps/web` both exit 0 with the current `.oxlintrc.json` warning set
- [x] 2.3 Put the `tsconfig.app.json` path aliases on `apps/web/tsconfig.json` so `bun test` resolves `@/`, switch `test` / `test:watch` to `bun test`, and verify `bun run --cwd apps/web test` and `bun test` from `apps/web` pass the current unit files including `@/` imports
- [x] 2.4 Remove `oxlint` and `vitest` from `apps/web` once the scripts no longer call them, retarget or drop the `.oxlintrc.json` `$schema` if it still points at the oxlint package, run `bun install`, and verify the lockfile no longer needs those runners

## 3. Format

- [x] 3.1 Point lint-staged at `bun fmt` for `apps/web/src/**/*.{ts,tsx}` and verify the hook config no longer calls Prettier
- [x] 3.2 Run `bun fmt` on the files it currently flags, then verify `bun fmt --check` on those web sources exits 0
- [x] 3.3 Remove the root Prettier dependency if nothing else uses it, and verify `bun install` succeeds

## 4. CI and docs

- [x] 4.1 Keep CI frontend jobs on the package scripts and verify the workflow still runs lint, typecheck, unit tests, and build
- [x] 4.2 Update `README.md`, `docs/auth-and-clients.md`, `apps/web/README.md`, and `.cursor/rules/watchily-context.mdc` for Bun 1.5.0 and the built-in commands, and verify none of those docs still present oxlint, Vitest, or Prettier as the frontend gate

## 5. Close-out

- [x] 5.1 Run `bun run --cwd apps/web lint`, `typecheck`, `test`, and `build` locally on Bun 1.5.0 and verify all four succeed
- [x] 5.2 Run `openspec validate bun-1-5-toolchain --strict` and verify it passes
