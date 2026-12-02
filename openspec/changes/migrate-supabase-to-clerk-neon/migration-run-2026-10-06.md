# Data migration run — 2026-10-06

Script: `scripts/migrate-supabase-to-clerk-neon.mjs`  
Command: `node --env-file=.env.local scripts/migrate-supabase-to-clerk-neon.mjs`

## Source (Supabase `jehowbdfqhteznmbyecu`)

| Table | Rows |
|-------|------|
| auth.users | 4 (all Google OAuth, no passwords) |
| profiles | 4 |
| user_providers | 19 |
| lists | 9 |
| list_items | 180 |
| likes | 0 |
| user_title_statuses | 83 |
| push_subscriptions | 0 |
| title_availability_cache | 120 |

## Clerk

| Email | Clerk user id | Notes |
|-------|---------------|--------|
| mauricioabh@gmail.com | `user_3KFbcMq2SXeOVVJyJF12LN6CU7k` | Reused existing (email); `external_id` set to Supabase UUID |
| timeonright@gmail.com | `user_3KKWFEvMCJVRAm82U5mREtxx4Nr` | Created |
| thepatogamer62@gmail.com | `user_3KKWFJTR8YHYy0uHZCYA4IWgWvc` | Created |
| luis.barragan.huerta.87@gmail.com | `user_3KKWFCzROLPiriS3mgDFIAQVVO7` | Created |

## Neon after (`calm-sound-96656349`)

| Table | Rows |
|-------|------|
| migration_user_map | 4 |
| profiles | 5 (4 migrated + prior e2e/test profile) |
| user_providers | 19 |
| lists | 9 |
| list_items | 180 |
| user_title_statuses | 83 |
| title_availability_cache | 120 |

### Spot-check

- mauricioabh@gmail.com: 8 lists, 178 items, 7 providers, 82 statuses
- luis…: 1 list, 2 items, 4 providers, 1 status
- thepatogamer62 / timeonright: providers only (no lists)

## Sign-in note

Users must use **Continue with Google** on Clerk (same emails). No password hashes existed in Supabase.
