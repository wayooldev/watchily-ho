/**
 * Migrate Supabase Auth users → Clerk + public data → Neon (remapped user ids).
 *
 * Usage:
 *   node --env-file=.env.local scripts/migrate-supabase-to-clerk-neon.mjs
 *   node --env-file=.env.local scripts/migrate-supabase-to-clerk-neon.mjs --dry-run
 *
 * Idempotent: reuses Clerk users matched by email / external_id; upserts Neon rows.
 */
import { createClerkClient } from "@clerk/backend";
import { createClient } from "@supabase/supabase-js";
import { neon } from "@neondatabase/serverless";

const DRY_RUN = process.argv.includes("--dry-run");
const SUPABASE_URL = process.env.NEXT_PUBLIC_SUPABASE_URL;
const SUPABASE_SECRET =
  process.env.SUPABASE_SECRET_KEY || process.env.SUPABASE_SERVICE_ROLE_KEY;
const CLERK_SECRET = process.env.CLERK_SECRET_KEY;
const DATABASE_URL =
  process.env.DATABASE_URL_UNPOOLED || process.env.DATABASE_URL;

if (!SUPABASE_URL || !SUPABASE_SECRET) {
  console.error("Missing NEXT_PUBLIC_SUPABASE_URL or SUPABASE_SECRET_KEY");
  process.exit(1);
}
if (!CLERK_SECRET?.startsWith("sk_")) {
  console.error("Missing CLERK_SECRET_KEY (sk_*)");
  process.exit(1);
}
if (!DATABASE_URL) {
  console.error("Missing DATABASE_URL / DATABASE_URL_UNPOOLED");
  process.exit(1);
}

const supabase = createClient(SUPABASE_URL, SUPABASE_SECRET, {
  auth: { persistSession: false, autoRefreshToken: false },
});
const clerk = createClerkClient({ secretKey: CLERK_SECRET });
const sql = neon(DATABASE_URL);

function splitName(full) {
  if (!full || typeof full !== "string") return { firstName: null, lastName: null };
  const parts = full.trim().split(/\s+/);
  if (parts.length === 1) return { firstName: parts[0], lastName: null };
  return { firstName: parts[0], lastName: parts.slice(1).join(" ") };
}

async function fetchAllAuthUsers() {
  const users = [];
  let page = 1;
  const perPage = 200;
  for (;;) {
    const { data, error } = await supabase.auth.admin.listUsers({
      page,
      perPage,
    });
    if (error) throw error;
    users.push(...(data.users ?? []));
    if ((data.users ?? []).length < perPage) break;
    page += 1;
  }
  return users;
}

async function fetchTable(table, columns = "*") {
  const { data, error } = await supabase.from(table).select(columns);
  if (error) throw new Error(`${table}: ${error.message}`);
  return data ?? [];
}

async function findOrCreateClerkUser(sbUser) {
  const email = sbUser.email?.toLowerCase();
  if (!email) {
    return { skipped: true, reason: "no email", oldUuid: sbUser.id };
  }

  const existingByExternal = await clerk.users.getUserList({
    externalId: [sbUser.id],
    limit: 1,
  });
  if (existingByExternal.data[0]) {
    return {
      clerkUserId: existingByExternal.data[0].id,
      email,
      oldUuid: sbUser.id,
      created: false,
      matched: "external_id",
    };
  }

  const existingByEmail = await clerk.users.getUserList({
    emailAddress: [email],
    limit: 1,
  });
  if (existingByEmail.data[0]) {
    const u = existingByEmail.data[0];
    if (!DRY_RUN && u.externalId !== sbUser.id) {
      try {
        await clerk.users.updateUser(u.id, { externalId: sbUser.id });
      } catch (e) {
        console.warn(
          `  warn: could not set external_id on ${email}:`,
          e instanceof Error ? e.message : e,
        );
      }
    }
    return {
      clerkUserId: u.id,
      email,
      oldUuid: sbUser.id,
      created: false,
      matched: "email",
    };
  }

  const meta = sbUser.user_metadata ?? {};
  const { firstName, lastName } = splitName(
    meta.full_name || meta.name || null,
  );
  const provider = sbUser.app_metadata?.provider;

  if (DRY_RUN) {
    return {
      clerkUserId: `dry_run_${sbUser.id.slice(0, 8)}`,
      email,
      oldUuid: sbUser.id,
      created: true,
      matched: "create",
      provider,
    };
  }

  const created = await clerk.users.createUser({
    emailAddress: [email],
    externalId: sbUser.id,
    firstName: firstName ?? undefined,
    lastName: lastName ?? undefined,
    skipPasswordRequirement: true,
    skipPasswordChecks: true,
    publicMetadata: {
      migratedFrom: "supabase",
      supabaseUserId: sbUser.id,
      supabaseProvider: provider ?? null,
    },
  });

  return {
    clerkUserId: created.id,
    email,
    oldUuid: sbUser.id,
    created: true,
    matched: "create",
    provider,
  };
}

async function upsertMap(oldUuid, clerkUserId, email) {
  if (DRY_RUN) return;
  await sql`
    insert into migration_user_map (old_uuid, clerk_user_id, email)
    values (${oldUuid}::uuid, ${clerkUserId}, ${email})
    on conflict (old_uuid) do update
      set clerk_user_id = excluded.clerk_user_id,
          email = excluded.email
  `;
}

async function migrateProfiles(profiles, idMap) {
  let n = 0;
  for (const p of profiles) {
    const clerkId = idMap.get(p.id);
    if (!clerkId) {
      console.warn(`  skip profile ${p.id}: no clerk map`);
      continue;
    }
    if (DRY_RUN) {
      n += 1;
      continue;
    }
    await sql`
      insert into profiles (
        id, email, display_name, avatar_url, country_code,
        library_status_filter, library_title_sort, created_at, updated_at
      ) values (
        ${clerkId},
        ${p.email},
        ${p.display_name},
        ${p.avatar_url},
        ${p.country_code ?? "MX"},
        ${p.library_status_filter ?? "all"},
        ${p.library_title_sort ?? "custom"},
        ${p.created_at},
        ${p.updated_at}
      )
      on conflict (id) do update set
        email = excluded.email,
        display_name = coalesce(excluded.display_name, profiles.display_name),
        avatar_url = coalesce(excluded.avatar_url, profiles.avatar_url),
        country_code = coalesce(excluded.country_code, profiles.country_code),
        library_status_filter = excluded.library_status_filter,
        library_title_sort = excluded.library_title_sort,
        updated_at = excluded.updated_at
    `;
    n += 1;
  }
  return n;
}

async function migrateUserProviders(rows, idMap) {
  let n = 0;
  for (const r of rows) {
    const clerkId = idMap.get(r.user_id);
    if (!clerkId) continue;
    if (DRY_RUN) {
      n += 1;
      continue;
    }
    await sql`
      insert into user_providers (id, user_id, provider_id, created_at)
      values (${r.id}::uuid, ${clerkId}, ${r.provider_id}, ${r.created_at})
      on conflict (user_id, provider_id) do nothing
    `;
    n += 1;
  }
  return n;
}

async function migrateLists(rows, idMap) {
  let n = 0;
  for (const r of rows) {
    const clerkId = idMap.get(r.user_id);
    if (!clerkId) continue;
    if (DRY_RUN) {
      n += 1;
      continue;
    }
    await sql`
      insert into lists (id, user_id, name, is_public, position, created_at, updated_at)
      values (
        ${r.id}::uuid,
        ${clerkId},
        ${r.name},
        ${r.is_public ?? false},
        ${r.position ?? 0},
        ${r.created_at},
        ${r.updated_at}
      )
      on conflict (id) do update set
        user_id = excluded.user_id,
        name = excluded.name,
        is_public = excluded.is_public,
        position = excluded.position,
        updated_at = excluded.updated_at
    `;
    n += 1;
  }
  return n;
}

async function migrateListItems(rows) {
  let n = 0;
  for (const r of rows) {
    if (DRY_RUN) {
      n += 1;
      continue;
    }
    await sql`
      insert into list_items (id, list_id, title_id, title_type, position, added_at)
      values (
        ${r.id}::uuid,
        ${r.list_id}::uuid,
        ${r.title_id},
        ${r.title_type},
        ${r.position ?? 0},
        ${r.added_at}
      )
      on conflict (list_id, title_id) do update set
        title_type = excluded.title_type,
        position = excluded.position
    `;
    n += 1;
  }
  return n;
}

async function migrateLikes(rows, idMap) {
  let n = 0;
  for (const r of rows) {
    const clerkId = idMap.get(r.user_id);
    if (!clerkId) continue;
    if (DRY_RUN) {
      n += 1;
      continue;
    }
    await sql`
      insert into likes (user_id, title_id, title_type, created_at)
      values (${clerkId}, ${r.title_id}, ${r.title_type}, ${r.created_at})
      on conflict (user_id, title_id) do nothing
    `;
    n += 1;
  }
  return n;
}

async function migrateStatuses(rows, idMap) {
  let n = 0;
  for (const r of rows) {
    const clerkId = idMap.get(r.user_id);
    if (!clerkId) continue;
    if (DRY_RUN) {
      n += 1;
      continue;
    }
    await sql`
      insert into user_title_statuses (user_id, title_id, status, updated_at)
      values (${clerkId}, ${r.title_id}, ${r.status}, ${r.updated_at})
      on conflict (user_id, title_id) do update set
        status = excluded.status,
        updated_at = excluded.updated_at
    `;
    n += 1;
  }
  return n;
}

async function migratePush(rows, idMap) {
  let n = 0;
  for (const r of rows) {
    const clerkId = idMap.get(r.user_id);
    if (!clerkId) continue;
    if (DRY_RUN) {
      n += 1;
      continue;
    }
    await sql`
      insert into push_subscriptions (
        id, user_id, endpoint, p256dh, auth, user_agent, created_at, updated_at
      ) values (
        ${r.id}::uuid,
        ${clerkId},
        ${r.endpoint},
        ${r.p256dh},
        ${r.auth},
        ${r.user_agent},
        ${r.created_at},
        ${r.updated_at}
      )
      on conflict (endpoint) do update set
        user_id = excluded.user_id,
        p256dh = excluded.p256dh,
        auth = excluded.auth,
        user_agent = excluded.user_agent,
        updated_at = excluded.updated_at
    `;
    n += 1;
  }
  return n;
}

async function migrateTitleCache(rows) {
  let n = 0;
  for (const r of rows) {
    if (DRY_RUN) {
      n += 1;
      continue;
    }
    await sql`
      insert into title_availability_cache (title_id, country_code, payload, refreshed_at)
      values (
        ${r.title_id},
        ${r.country_code ?? "MX"},
        ${JSON.stringify(r.payload)}::jsonb,
        ${r.refreshed_at}
      )
      on conflict (title_id, country_code) do update set
        payload = excluded.payload,
        refreshed_at = excluded.refreshed_at
    `;
    n += 1;
  }
  return n;
}

async function main() {
  console.log(DRY_RUN ? "=== DRY RUN ===" : "=== LIVE MIGRATION ===");

  const authUsers = await fetchAllAuthUsers();
  console.log(`Supabase auth users: ${authUsers.length}`);

  const idMap = new Map(); // old uuid → clerk id
  const results = [];

  for (const u of authUsers) {
    const r = await findOrCreateClerkUser(u);
    results.push(r);
    if (r.clerkUserId && !r.skipped) {
      idMap.set(r.oldUuid, r.clerkUserId);
      await upsertMap(r.oldUuid, r.clerkUserId, r.email);
      console.log(
        `  ${r.created ? "CREATE" : "REUSE"} ${r.email} → ${r.clerkUserId} (${r.matched})`,
      );
    } else {
      console.log(`  SKIP ${r.oldUuid}: ${r.reason}`);
    }
  }

  const [
    profiles,
    providers,
    lists,
    listItems,
    likes,
    statuses,
    pushSubs,
    titleCache,
  ] = await Promise.all([
    fetchTable("profiles"),
    fetchTable("user_providers"),
    fetchTable("lists"),
    fetchTable("list_items"),
    fetchTable("likes"),
    fetchTable("user_title_statuses"),
    fetchTable("push_subscriptions"),
    fetchTable("title_availability_cache"),
  ]);

  console.log("\nSource row counts:");
  console.log({
    profiles: profiles.length,
    providers: providers.length,
    lists: lists.length,
    listItems: listItems.length,
    likes: likes.length,
    statuses: statuses.length,
    push: pushSubs.length,
    titleCache: titleCache.length,
  });

  const counts = {
    profiles: await migrateProfiles(profiles, idMap),
    providers: await migrateUserProviders(providers, idMap),
    lists: await migrateLists(lists, idMap),
    listItems: await migrateListItems(listItems),
    likes: await migrateLikes(likes, idMap),
    statuses: await migrateStatuses(statuses, idMap),
    push: await migratePush(pushSubs, idMap),
    titleCache: await migrateTitleCache(titleCache),
  };

  console.log("\nMigrated / upserted:");
  console.log(counts);

  if (!DRY_RUN) {
    const neonCounts = await sql`
      select
        (select count(*)::int from migration_user_map) as migration_map,
        (select count(*)::int from profiles) as profiles,
        (select count(*)::int from user_providers) as user_providers,
        (select count(*)::int from lists) as lists,
        (select count(*)::int from list_items) as list_items,
        (select count(*)::int from likes) as likes,
        (select count(*)::int from user_title_statuses) as statuses,
        (select count(*)::int from push_subscriptions) as push,
        (select count(*)::int from title_availability_cache) as title_cache
    `;
    console.log("\nNeon totals after:");
    console.log(neonCounts[0]);

    const sample = await sql`
      select m.email, m.old_uuid, m.clerk_user_id,
        (select count(*)::int from lists l where l.user_id = m.clerk_user_id) as lists,
        (select count(*)::int from list_items li
           join lists l on l.id = li.list_id
           where l.user_id = m.clerk_user_id) as list_items,
        (select count(*)::int from user_providers up where up.user_id = m.clerk_user_id) as providers,
        (select count(*)::int from user_title_statuses s where s.user_id = m.clerk_user_id) as statuses
      from migration_user_map m
      order by m.email
    `;
    console.log("\nSpot-check per migrated user:");
    for (const row of sample) {
      console.log(
        `  ${row.email}: lists=${row.lists} items=${row.list_items} providers=${row.providers} statuses=${row.statuses}`,
      );
    }
  }

  console.log("\nDone.");
  console.log(
    "Note: all users were Google OAuth on Supabase — they sign in with Google on Clerk (email match). No password hashes to import.",
  );
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
