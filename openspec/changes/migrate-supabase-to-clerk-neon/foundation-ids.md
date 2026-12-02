# Foundation IDs (no secrets)

Recorded for task 1.1 — keys live in `.env.local` / Vercel only.

## Clerk

| Field | Value |
|-------|-------|
| Application | Watchily |
| Application ID | `app_3K6JDUia51z8xGzt9j3cR1d4PWy` |
| Dev instance ID | `ins_3K6JDWOp39POpRNj33zKiUdPeaD` |
| Dashboard | https://dashboard.clerk.com |

## Neon

| Field | Value |
|-------|-------|
| Project name | watchily |
| Project ID | `calm-sound-96656349` |
| Region | `aws-us-east-1` |
| Postgres | 17 |
| Default branch | `br-calm-thunder-b8ko5mc0` |
| Endpoint | `ep-broad-night-b8bxn5a6` |
| Database | `neondb` |
| Console | https://console.neon.tech/app/projects/calm-sound-96656349 |

## Env vars (local)

- `NEXT_PUBLIC_CLERK_PUBLISHABLE_KEY`
- `CLERK_SECRET_KEY`
- `DATABASE_URL` (pooled)
- `DATABASE_URL_UNPOOLED` (direct, for drizzle-kit migrate/push)
