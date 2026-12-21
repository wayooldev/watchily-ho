# Watchily web

Vite + React SPA in `apps/web`. Bun 1.5.0 is the local and CI toolchain.

## Commands

From `apps/web`:

```bash
bun run dev          # Vite dev server
bun run typecheck    # bun check
bun run lint         # bun lint, using .oxlintrc.json
bun run test         # bun test
bun run build        # bun check && vite build
bun fmt              # formatter, using the repo .prettierrc
```

From the repo root, the same gates are `bun run --cwd apps/web typecheck`, `lint`, `test`, and `build`.

Type-aware lint stays off. The editor still uses the TypeScript language server.
