-- Watchily schema (Clerk text user ids). Mirrors Drizzle/Neon public tables.

CREATE TABLE IF NOT EXISTS profiles (
  id text PRIMARY KEY,
  email text,
  display_name text,
  avatar_url text,
  country_code text DEFAULT 'MX',
  library_status_filter text NOT NULL DEFAULT 'all',
  library_title_sort text NOT NULL DEFAULT 'custom',
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now(),
  CONSTRAINT profiles_library_status_filter_check
    CHECK (library_status_filter IN ('all', 'watching', 'finished')),
  CONSTRAINT profiles_library_title_sort_check
    CHECK (library_title_sort IN ('custom', 'asc', 'desc'))
);

CREATE TABLE IF NOT EXISTS user_providers (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id text NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
  provider_id text NOT NULL,
  created_at timestamptz DEFAULT now(),
  CONSTRAINT user_providers_user_id_provider_id_key UNIQUE (user_id, provider_id)
);
CREATE INDEX IF NOT EXISTS idx_user_providers_user_id ON user_providers(user_id);

CREATE TABLE IF NOT EXISTS lists (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id text NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
  name text NOT NULL,
  is_public boolean DEFAULT false,
  position integer NOT NULL DEFAULT 0,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_lists_user_id ON lists(user_id);
CREATE INDEX IF NOT EXISTS idx_lists_user_id_position ON lists(user_id, position);

CREATE TABLE IF NOT EXISTS list_items (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  list_id uuid NOT NULL REFERENCES lists(id) ON DELETE CASCADE,
  title_id text NOT NULL,
  title_type text NOT NULL,
  position integer NOT NULL DEFAULT 0,
  added_at timestamptz DEFAULT now(),
  CONSTRAINT list_items_list_id_title_id_key UNIQUE (list_id, title_id),
  CONSTRAINT list_items_title_type_check CHECK (title_type IN ('movie', 'series'))
);
CREATE INDEX IF NOT EXISTS idx_list_items_list_id ON list_items(list_id);
CREATE INDEX IF NOT EXISTS idx_list_items_title_id ON list_items(title_id);
CREATE INDEX IF NOT EXISTS idx_list_items_list_id_position ON list_items(list_id, position);

CREATE TABLE IF NOT EXISTS likes (
  user_id text NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
  title_id text NOT NULL,
  title_type text NOT NULL,
  created_at timestamptz DEFAULT now(),
  CONSTRAINT likes_pkey PRIMARY KEY (user_id, title_id),
  CONSTRAINT likes_title_type_check CHECK (title_type IN ('movie', 'series'))
);
CREATE INDEX IF NOT EXISTS idx_likes_user_id ON likes(user_id);
CREATE INDEX IF NOT EXISTS idx_likes_title_id ON likes(title_id);

CREATE TABLE IF NOT EXISTS user_title_statuses (
  user_id text NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
  title_id text NOT NULL,
  status text NOT NULL,
  updated_at timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT user_title_statuses_pkey PRIMARY KEY (user_id, title_id),
  CONSTRAINT user_title_statuses_status_check CHECK (status IN ('watching', 'finished'))
);
CREATE INDEX IF NOT EXISTS idx_user_title_statuses_user_id ON user_title_statuses(user_id);
CREATE INDEX IF NOT EXISTS idx_user_title_statuses_user_status ON user_title_statuses(user_id, status);

CREATE TABLE IF NOT EXISTS pairing_codes (
  code text PRIMARY KEY,
  exchange_token text,
  user_id text REFERENCES profiles(id) ON DELETE CASCADE,
  clerk_sign_in_token text,
  expires_at timestamptz NOT NULL DEFAULT (now() + interval '10 minutes'),
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_pairing_codes_expires ON pairing_codes(expires_at);

CREATE TABLE IF NOT EXISTS push_subscriptions (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id text NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
  endpoint text NOT NULL UNIQUE,
  p256dh text NOT NULL,
  auth text NOT NULL,
  user_agent text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_push_subscriptions_user_id ON push_subscriptions(user_id);

CREATE TABLE IF NOT EXISTS title_availability_cache (
  title_id text NOT NULL,
  country_code text NOT NULL DEFAULT 'MX',
  payload jsonb NOT NULL,
  refreshed_at timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT title_availability_cache_pkey PRIMARY KEY (title_id, country_code)
);
CREATE INDEX IF NOT EXISTS title_availability_cache_refreshed_at_idx
  ON title_availability_cache(refreshed_at);

CREATE TABLE IF NOT EXISTS migration_user_map (
  old_uuid uuid PRIMARY KEY,
  clerk_user_id text NOT NULL UNIQUE,
  email text,
  created_at timestamptz NOT NULL DEFAULT now()
);
