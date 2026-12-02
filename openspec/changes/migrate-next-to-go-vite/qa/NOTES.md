# Visual QA — migrate-next-to-go-vite

Date: 2026-12-02

Production base: https://watchily.wayool.com  
API: https://api.watchily.wayool.com

## Checklist

| Surface | Result | Notes |
|---------|--------|-------|
| Web home (signed out) | OK | Hero + Sign in; Clerk loads after brief delay |
| Web search | OK | Search heading + form |
| Web library (signed in, e2e) | OK | Playwright authenticated suite |
| TV `/tv` pairing | OK | Code + Status pending after pair/start |
| `/api` rewrite | OK | Unsigned → 401; pair/start → 200 |

## Screenshots

- `web-home.png` — signed-out landing
- `tv-home.png` — TV pairing entry
- `web-search.png` — search page

## Playwright (local Vite → Go API)

- Chromium smoke/auth signed-out: **11 passed**
- Chromium authenticated (Bearer JWT): **5 passed** (likes GET, library UI, like/unlike mutation)
