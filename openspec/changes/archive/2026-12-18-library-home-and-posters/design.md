## Context

See proposal.md — Why. Spec baseline already in `openspec/specs/library-ia` (`/` → `/library`, `/popular` → `/search`); Vite cutover reintroduced a standalone `PopularPage` titled “Inicio”, PWA `start_url: /popular`, settings onboarding → `/popular`, and Clerk `/sign-in` without `fallbackRedirectUrl`. Posters flow: library boot cache → enrich; discovery via `GET /api/titles/popular` / search → `TitleTile` only paints `poster.startsWith("http")`.

## Goals / Non-Goals

**Goals:**
- Single signed-in home: `/library` from every entry path we control.
- Restore `/popular` → `/search` and drop the standalone Inicio surface.
- Make posters reliable end-to-end for library + empty-search discovery.
- Prefer minimal diff; reuse Search’s existing popular grid.

**Non-Goals:**
- Redesigning Search or Library IA beyond entry/poster fixes.
- Changing TV native / Android home (web + hosted TV only unless the same `/popular` link is shared).
- Rebuilding streaming providers or SA contracts wholesale.
- Guaranteeing posters when all upstreams return no image metadata.

## Decisions

### 1. Delete standalone Popular route; redirect `/popular` → `/search`
- **Choice:** Replace `PopularPage` with `<Navigate to="/search" replace />` (or equivalent). Keep discovery only on empty Search.
- **Why:** Matches existing `library-ia` and the product call that “Inicio popular” must not exist.
- **Alt:** Keep PopularPage but unlinked — rejected; still a reachable “home-like” page.

### 2. Centralize post-auth redirect to `/library`
- **Choice:** Set `fallbackRedirectUrl="/library"` (and force where Clerk requires) on `SignIn` / `SignUp` pages, home embed, and `SignInButton`. Optionally set ClerkProvider `afterSignInUrl` / sign-in fallback if the SDK version supports it without fighting path routing.
- **Why:** `/sign-in` today has no redirect; only HomePage embed does.
- **Alt:** Rely only on HomePage `/` → Navigate — rejected; OAuth/PWA/modal bypass `/`.

### 3. PWA `start_url` and shortcuts
- **Choice:** `start_url: "/library"`. Update or remove the “Populares” shortcut (point to `/search` or drop). Keep Library + Search shortcuts.
- **Why:** Installed app currently opens Popular.
- **Note:** Existing installs may cache the old manifest until refresh/reinstall; document in tasks.

### 4. Onboarding save → `/library`
- **Choice:** Change `settings-form` `redirectOnSave` destination from `/popular` to `/library`.
- **Why:** First-time setup currently dumps users on Inicio.

### 5. Poster recovery (diagnose then fix)
- **Choice:** Reproduce with Network: boot `titles[*].poster`, enrich responses, empty-search/`/api/titles/popular` payloads. Fix the thinnest layer that fails:
  1. API normalization / SA `imageSet` keys if posters exist upstream but never reach JSON.
  2. Enrich/auth or empty-cache path if library never hydrates.
  3. Client only if URL is present but rejected (e.g. protocol-relative) — normalize to `https:`.
- **Why:** Without a live authenticated sample we should not rewrite the whole streaming stack.
- **Alt:** Always show initials — rejected; product needs posters.

### 6. Popular API while Search owns discovery
- **Choice:** Keep `GET /api/titles/popular` for the Search empty-grid client; do not remove the endpoint in this change. Optionally later align query params (`country`, `page`) — out of critical path unless posters depend on it.
- **Why:** Frontend already calls that URL from `PopularInfiniteGrid` inside Search.

### 7. Library membership never vanishes after enrich
- **Choice:** Use `applyLibraryProviderFilter` on My Library / list surfaces so platform chips may trim badges but never drop a saved title when enrich returns non-matching sources. Keep `filterTitlesByUserProviders` for discovery (search/popular).
- **Why:** Users expect list membership to persist until they remove the title.

## Risks / Trade-offs

- [Installed PWAs keep old `start_url`] → Mitigation: bump manifest or instruct reinstall; `id`/`start_url` change helps new installs.
- [Clerk dashboard “after sign-in” overrides component props] → Mitigation: verify in Clerk Dashboard; align allowed redirect URLs to `/library`.
- [Watchmode quota / missing VPS keys → no posters] → Mitigation: ensure SA fallback maps posters; surface empty state if both fail; check `deploy/watchily` env.
- [Users bookmarked `/popular`] → Mitigation: redirect to `/search` preserves discovery.

## Migration Plan

1. Ship web redirect + Clerk + manifest + settings redirect (safe, no API dependency).
2. Ship poster API/client fixes once root cause confirmed.
3. Verify production: open PWA/start, sign-in, library tiles, empty search posters.
4. Rollback: revert web deploy; API poster changes should be backward compatible (additive fields).

## Open Questions

- None blocking apply: Popular-as-home removal and library entry are decided. Poster root cause is a first implementation task (spike-in-apply), not a design fork.
