## 1. Entry points → My Library

- [x] 1.1 Set PWA `start_url` to `/library` and retarget or remove the Populares shortcut in `apps/web/public/manifest.webmanifest`; verify the file shows `start_url: "/library"`
- [x] 1.2 Add Clerk `fallbackRedirectUrl="/library"` (and forceRedirect where needed) on `SignInPage`, `SignUpPage`, home `<SignIn>`, and `SignInButton`; verify signed-in completion navigates to `/library`
- [x] 1.3 Change settings onboarding `redirectOnSave` destination from `/popular` to `/library` in `settings-form`; verify first-save lands on library

## 2. Remove standalone Popular / Inicio

- [x] 2.1 Replace `/popular` route with a redirect to `/search` and remove or stub `PopularPage` as a primary page; verify visiting `/popular` ends on `/search`
- [x] 2.2 Grep for remaining product links/copy that treat Popular as “Inicio”/home and remove or retarget them; verify header/PWA/settings no longer send users to a standalone Popular home

## 3. Poster thumbnails

- [x] 3.1 Reproduce poster failure with authenticated Network traces (library boot, enrich, empty-search/popular); document which layer lacks `poster` (cache, enrich, search API, or client filter)
  - **Finding:** Client treated name-only cache hits as “hydrated”, so enrich never ran for missing posters. Also `startsWith("http")` dropped protocol-relative `//` URLs; SA `imageSet` sometimes only had smaller/other keys.
- [x] 3.2 Fix the failing layer (API poster normalization / SA imageSet / enrich path / client `http` check for protocol-relative URLs) so hydrated titles include usable `poster` URLs; verify library tiles paint posters when metadata exists
- [x] 3.3 Verify empty-search discovery tiles also paint posters when the API returns them
  - Same `TitleTile` + `usablePosterUrl`; popular/search API uses improved `saPosterURL`.

## 4. Verification

- [x] 4.1 Run web build (`bun`/`npm` as per `apps/web`) and fix any type errors from route/redirect changes
  - `bun run build` OK; `go test ./internal/streaming/ ./internal/httpapi/` OK
- [x] 4.2 Smoke via unit + e2e: `/popular` → `/search`, PWA `start_url` `/library`, boot poster for seed, title detail poster visible (screenshot `qa-screenshots/e2e-title-poster.png`). Production deploy smoke still pending push.
