# Schema de base de datos (Postgres)

Proyecto: **Watchily** — runtime en Postgres VPS (`shared-postgres`, DB `watchily`). Auth: Clerk (`profiles.id` = Clerk user id, `text`).

SQL canónico: `apps/api/migrations/`. La API Go autoriza por JWT; no hay RLS de Supabase en runtime.

---

## Tablas

### `public.profiles`

Perfil extendido del usuario (id = Clerk user id).

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| id | text | NO | — | PK = Clerk user id |
| email | text | YES | — | |
| display_name | text | YES | — | |
| avatar_url | text | YES | — | |
| country_code | text | YES | `'MX'` | |
| library_status_filter | text | NO | `'all'` | `all` \| `watching` \| `finished` |
| library_title_sort | text | NO | `'custom'` | `custom` \| `asc` \| `desc` |
| created_at | timestamptz | YES | now() | |
| updated_at | timestamptz | YES | now() | |

---

### `public.user_providers`

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| id | uuid | NO | gen_random_uuid() | PK |
| user_id | text | NO | — | FK → profiles |
| provider_id | text | NO | — | |
| created_at | timestamptz | YES | now() | |

- **Único:** `(user_id, provider_id)`.

---

### `public.lists`

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| id | uuid | NO | gen_random_uuid() | PK |
| user_id | text | NO | — | FK → profiles |
| name | text | NO | — | |
| is_public | boolean | YES | false | |
| position | integer | NO | 0 | Orden custom |
| created_at | timestamptz | YES | now() | |
| updated_at | timestamptz | YES | now() | |

- **Índice:** `(user_id, position)`.

---

### `public.list_items`

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| id | uuid | NO | gen_random_uuid() | PK |
| list_id | uuid | NO | — | FK → lists |
| title_id | text | NO | — | |
| title_type | text | NO | — | `movie` \| `series` |
| position | integer | NO | 0 | Orden dentro de la lista |
| added_at | timestamptz | YES | now() | |

- **Único:** `(list_id, title_id)`.

---

### `public.likes`

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| user_id | text | NO | — | FK → profiles, PK compuesta |
| title_id | text | NO | — | PK compuesta |
| title_type | text | NO | — | `movie` \| `series` |
| created_at | timestamptz | YES | now() | |

---

### `public.user_title_statuses`

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| user_id | text | NO | — | FK → profiles, PK compuesta |
| title_id | text | NO | — | PK compuesta |
| status | text | NO | — | `watching` \| `finished` |
| updated_at | timestamptz | NO | now() | |

---

### `public.pairing_codes`

Códigos de vinculación TV (second-screen). Claim en phone/web; exchange en TV con Clerk Sign-in Token.

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| code | text | NO | — | PK, código de 6 dígitos |
| exchange_token | text | YES | — | Token de intercambio |
| user_id | text | YES | — | FK → profiles |
| clerk_sign_in_token | text | YES | — | Ticket Clerk para la TV |
| expires_at | timestamptz | NO | now()+10m | |
| created_at | timestamptz | NO | now() | |

---

### `public.push_subscriptions`

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| id | uuid | NO | gen_random_uuid() | PK |
| user_id | text | NO | — | FK → profiles |
| endpoint | text | NO | — | Único |
| p256dh | text | NO | — | |
| auth | text | NO | — | |
| user_agent | text | YES | — | |
| created_at | timestamptz | YES | now() | |
| updated_at | timestamptz | YES | now() | |

---

### `public.title_availability_cache`

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| title_id | text | NO | — | PK compuesta |
| country_code | text | NO | `'MX'` | PK compuesta |
| payload | jsonb | NO | — | |
| refreshed_at | timestamptz | NO | now() | |

---

### `public.migration_user_map`

Mapa histórico Supabase uuid → Clerk id (solo migración; no path de producto).

| Columna | Tipo | Nullable | Default | Descripción |
|---------|------|----------|---------|-------------|
| old_uuid | uuid | NO | — | PK |
| clerk_user_id | text | NO | — | Único |
| email | text | YES | — | |
| created_at | timestamptz | NO | now() | |

---

## Migraciones

- `apps/api/migrations/000001_init.up.sql` — schema actual (Clerk text ids).
