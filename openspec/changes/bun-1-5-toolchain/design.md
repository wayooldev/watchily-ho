## Context

See proposal.md for motivation. Today the repo pins Bun 1.4.5, CI installs that version, and the web scripts are `tsc -b`, `oxlint`, `vitest run`, plus Prettier in lint-staged. The last production Vercel build installed with Bun 1.4.4 even though `packageManager` says 1.4.5. `apps/web/tsconfig.json` is solution-style (`files: []` plus references); `@/*` lives in `tsconfig.app.json`. A bare `bun test` currently fails those alias imports. `bun lint` already reads `.oxlintrc.json` and reports the same 29 warnings as oxlint. `bun check` already typechecks the two referenced projects. `bun fmt` reads `.prettierrc` and currently disagrees with Prettier 3.8.4 on a few TypeScript unions.

## Goals / Non-Goals

**Goals:**

- One Bun 1.5.0 binary for local, CI, and the Vercel web install/build.
- The same check, lint, test, and format commands on a laptop and in CI.
- Keep the current lint warning contract, the current unit suite, Vite bundling, and Playwright e2e.

**Non-Goals:**

- `bun compile`, a Bun HTTP server, or any Go API change.
- `bun lint --type-aware`.
- Replacing the editor TypeScript language server.
- Changing product UI, auth, or TV clients.

## Decisions

### 1. Pin 1.5.0 in package metadata and in every Bun install surface

Set root `packageManager` to `bun@1.5.0` and `apps/web` `engines.bun` to `>=1.5.0`. Set `bun-version: "1.5.0"` in `ci.yml`, `e2e.yml`, and `lighthouse.yml`.

On Vercel, pin both install and build, because the container Bun is not 1.5.0 and `installCommand` alone does not choose the build binary:

- `installCommand`: `cd ../.. && bash scripts/vercel-bun.sh install --frozen-lockfile`
- `buildCommand`: `bash ../../scripts/vercel-bun.sh run build`

`scripts/vercel-bun.sh` runs the host Bun when it is already 1.5.0. Otherwise it installs Bun 1.5.0 from bun.sh into a temp directory and executes that binary. The first preview showed that `bunx bun@1.5.0` downloaded the package and then exited 1 with no Bun output. The next preview showed the Vercel Bun install step has host Bun 1.4.4 and no `npm` on `PATH`, so the helper uses the official installer. `bunVersion` stays unset; this project does not run Vercel Functions on Bun.

### 2. Keep the existing script names and point them at the built-in commands

Bun 1.5 runs a `package.json` script when the command is `check`, `lint`, `fmt`, or `compile`. Inside that script, the same name is the built-in. `bun test` and `bun build` always run the built-in. `--no-script` is the escape hatch for a tool that runs in a project it does not own. This repo owns `apps/web/package.json`, and CI, the monorepo root, and Vercel already call those scripts.

Keep the current names and change only the script bodies:

- `"typecheck": "bun check"`
- `"lint": "bun lint"`
- `"test": "bun test"`
- `"test:watch": "bun test --watch"`
- `"build": "bun check && vite build"`
- root format path: `bun fmt` / `bun fmt --check`

Do not add scripts named `check`, `fmt`, or `compile`. Keep `typecheck` rather than renaming it to `check`, so a bare `bun check` in `apps/web` stays the type checker even if an older Bun is still on `PATH`. From `apps/web`, `bun lint` runs the `lint` script, and that script runs the built-in linter. `bun test` runs the test runner even while a `test` script exists.

Root and CI keep `bun run --cwd apps/web lint`, `typecheck`, `test`, and `build`. Keep `dev` and `preview` on Vite. Keep `typescript` in `apps/web` for the editor.

Alternatives considered:

- `--no-script` on every colliding command. Unnecessary once the scripts call the built-ins, and it hides the documented migration (`"lint": "bun lint"`).
- Delete the `lint` script so `bun lint` is the linter directly. That breaks `bun run lint` and the current root/CI callers for no gain.
- Keep `tsc`, oxlint, Vitest, and Prettier and only bump the Bun pin. That leaves local 1.5 unused for the gates this change adopts.

### 3. Put the app path aliases on the tsconfig `bun test` actually loads

`apps/web/tsconfig.json` is solution-style, so `bun test` does not follow `tsconfig.app.json`. Bun 1.5 has no working `[test].tsconfig` bunfig key, and a top-level bunfig `tsconfig` is ignored. Copy the `paths` from `tsconfig.app.json` onto `apps/web/tsconfig.json`, keep `files: []` and the project references, and leave the editor projects unchanged. `bun test --tsconfig-override tsconfig.app.json` also resolves `@/`, but bare `bun test` would still fail.

Keep existing `from "vitest"` imports; Bun 1.5 treats `"vitest"` as a built-in module. After the `vitest` package is removed, add `@types/bun` and `apps/web/tsconfig.test.json` with `"types": ["bun-types/vitest"]` so the editor and `bun check` still type the test files. Do not add jsdom; the current suite does not need a DOM.

Alternative considered: rewrite tests to relative imports or `bun:test`. Unnecessary once the solution tsconfig exposes the same aliases.

### 4. Lint keeps `.oxlintrc.json` and does not turn on type-aware rules

`bun lint` continues to load `apps/web/.oxlintrc.json`. Leave type-aware rules off so CI keeps the current warning set. `oxlint` can leave `apps/web` devDependencies after the script switch; if `$schema` still points at `./node_modules/oxlint/configuration_schema.json`, retarget or drop that path so the config does not depend on the removed package. Update `apps/web/README.md` so it no longer describes oxlint as the project linter.

### 5. Format with `bun fmt` and accept the Prettier-config rewrite

Keep `.prettierrc`. Point lint-staged at `bun fmt` for `apps/web/src/**/*.{ts,tsx}`. Run `bun fmt` once on the files it currently flags so the tree matches the new formatter. Remove Prettier from the format path; drop the package if nothing else imports it. `vitest` leaves `apps/web` after the test script switch.

Alternative considered: stay on Prettier 3.8.4 until `bun fmt` matches it byte for byte. The user asked for the 1.5 formatter on local and CI, so the one-time rewrite is in scope.

### 6. Docs follow the pin and the real commands

Update `README.md`, `docs/auth-and-clients.md`, and `.cursor/rules/watchily-context.mdc` to Bun 1.5.0 and the built-in commands. `docs/auth-and-clients.md` already says frontend unit tests are `bun test`; after this change that sentence is accurate.

## Risks / Trade-offs

- [Vercel `bunx bun@1.5.0` exits 1 after downloading the package] → Run install and build through `scripts/vercel-bun.sh`, which installs Bun 1.5.0 from bun.sh when the host Bun is not 1.5.0, then read the next deploy log for `vercel-bun: using bun 1.5.0`, `bun install v1.5.0`, and a successful `bun check`.
- [`bun lint` runs the `lint` script instead of the linter] → Set `"lint": "bun lint"`. Inside the script, `bun lint` is the linter. Do not add `check` or `fmt` scripts.
- [`bun test` misses `@/` because `tsconfig.json` is solution-style] → Copy the `tsconfig.app.json` path aliases onto `apps/web/tsconfig.json`; verify the eight current unit files pass.
- [`bun check` follows TypeScript 7.1 while the editor uses ~7.0.2] → CI and the build script use `bun check`. If 7.1 reports a new error, fix the source; do not fall back to `tsc` in CI.
- [`bun fmt` rewrites files Prettier 3.8.4 accepts] → One format commit, then lint-staged keeps using `bun fmt`.
- [Windows `\` path edge cases in Bun 1.5] → Keep repo paths on `/` in scripts and config; verify unit tests and lint on the Windows checkout.

## Migration Plan

1. Land the pin, scripts, Vercel commands, CI versions, format rewrite, and docs together so local, CI, and Vercel do not split across 1.4 and 1.5.
2. Confirm the Vercel preview/production build log shows Bun 1.5.0 and ● Ready.
3. Rollback is reverting that commit: restore the 1.4.5 pins and the previous `tsc` / oxlint / Vitest / Prettier scripts.

## Open Questions

None. Type-aware lint stays a later change.
