## Why

After the Vite cutover, logged-in users often land on a standalone **Inicio** (`/popular`) instead of My Library — via PWA `start_url`, onboarding save, and incomplete Clerk redirects — even though `library-ia` already defines authenticated home as `/library` and `/popular` → `/search`. At the same time, movie/series poster thumbnails often fail to paint (empty cache, enrich gaps, or search payloads without usable `poster` URLs).

## What Changes

- **BREAKING (product IA):** Remove the standalone Popular / “Inicio” page as a destination. `/popular` redirects to `/search` (empty search = popular discovery grid). Delete or stub out `PopularPage` as a primary route.
- Make **My Library** the only post-auth home: PWA `start_url`, Clerk sign-in/sign-up/modal redirects, and settings onboarding save all go to `/library`.
- Keep popular **discovery** only inside Search (empty query), not as a separate home.
- Restore reliable **poster thumbnails** on library tiles (and discovery grids): boot/enrich and popular/search responses must deliver `https` poster URLs the client can render; fix gaps found in cache/API mapping.

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- `library-ia`: Reaffirm authenticated home + `/popular` → `/search`; add post-auth entry points (PWA, Clerk, onboarding) MUST open `/library`; no standalone Inicio/Popular home.
- `vite-bun-web`: PWA manifest `start_url` (and shortcuts) MUST prefer My Library for signed-in product entry; posters on title tiles MUST render when the API provides a poster URL.
- `go-api-backend`: Library boot/enrich and titles popular/search MUST return hydrated titles with usable poster URLs when upstream metadata exists; document/fix the failure modes that leave tiles without posters.

## Impact

- Web: `manifest.webmanifest`, `SignInPage` / `SignUpPage` / `SignInButton`, `settings-form` redirect, `App.tsx` routes (`/popular` → redirect), remove or thin `PopularPage`.
- API: `handleTitlesPopular` / search / library boot+enrich poster normalization; possible cache backfill behavior.
- Docs/env: none expected beyond IA notes if README mentions Popular as home.
- Linear: `[WAT]` issue optional when applying.
