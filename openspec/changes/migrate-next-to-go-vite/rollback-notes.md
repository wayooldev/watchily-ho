# Rollback notes (Neon / Next)

- Keep Neon project read-only for at least 14 days after Go/Vite cutover.
- Previous Vercel Next deployment remains rollback target until SPA cutover is soak-tested.
- VPS API rollback: `docker rm -f watchily-api watchily-worker` and point nginx away / remove `api.watchily.wayool.com` site.
- DB password source of truth on VPS: `/root/postgres/app-passwords.env` (`watchily_PASSWORD`).
- Do not drop VPS `watchily` database during soak window.
