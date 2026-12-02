import { useEffect, useState } from "react";
import { useAuth } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { LibraryContent } from "@/components/library-content";
import type {
  LibraryPrefs,
  ListSection,
  StatusMap,
  WatchStatus,
} from "@/types/library";
import type { UnifiedTitle } from "@/types/streaming";

type ListRow = { id: string; name: string; item_count: number };
type ListItem = { id: string; title_id: string; title_type: string };

type LibraryCachePayload = {
  sections: ListSection[];
  prefs: LibraryPrefs;
  statusMap: StatusMap;
  providerIds: string[];
  country: string;
  savedAt: number;
};

const LIBRARY_CACHE_TTL_MS = 30 * 60 * 1000;

function stubTitle(id: string, titleType: string): UnifiedTitle {
  return {
    id,
    name: "",
    type: titleType === "series" ? "series" : "movie",
    sources: undefined,
  };
}

function cacheKey(userId: string) {
  return `watchily:library-boot:${userId}`;
}

function readLibraryCache(userId: string): LibraryCachePayload | null {
  try {
    const raw = sessionStorage.getItem(cacheKey(userId));
    if (!raw) return null;
    const parsed = JSON.parse(raw) as LibraryCachePayload;
    if (!parsed?.sections || !Array.isArray(parsed.sections)) return null;
    if (Date.now() - (parsed.savedAt || 0) > LIBRARY_CACHE_TTL_MS) return null;
    return parsed;
  } catch {
    return null;
  }
}

function writeLibraryCache(
  userId: string,
  payload: Omit<LibraryCachePayload, "savedAt">,
) {
  try {
    sessionStorage.setItem(
      cacheKey(userId),
      JSON.stringify({ ...payload, savedAt: Date.now() }),
    );
  } catch {
    // ignore quota
  }
}

export function LibraryPage() {
  const { t } = useTranslation();
  const { getToken, isLoaded, isSignedIn, userId } = useAuth();
  const [sections, setSections] = useState<ListSection[] | null>(null);
  const [prefs, setPrefs] = useState<LibraryPrefs>({
    statusFilter: "all",
    titleSort: "custom",
  });
  const [statusMap, setStatusMap] = useState<StatusMap>({});
  const [providerIds, setProviderIds] = useState<string[]>([]);
  const [country, setCountry] = useState("MX");
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isLoaded || !isSignedIn || !userId) return;

    const cached = readLibraryCache(userId);
    if (cached) {
      setSections(cached.sections);
      setPrefs(cached.prefs);
      setStatusMap(cached.statusMap);
      setProviderIds(cached.providerIds);
      setCountry(cached.country || "MX");
    }

    let cancelled = false;
    (async () => {
      try {
        const token = await getToken();
        const headers = { Authorization: `Bearer ${token}` };
        const [listsRes, prefsRes, statusRes, providersRes, profileRes] =
          await Promise.all([
            fetch("/api/lists", { headers }),
            fetch("/api/library/prefs", { headers }),
            fetch("/api/watch-status", { headers }),
            fetch("/api/profile/providers", { headers }),
            fetch("/api/profile", { headers }),
          ]);
        if (!listsRes.ok) throw new Error(await listsRes.text());
        const listsJson = (await listsRes.json()) as { lists: ListRow[] };
        const lists = listsJson.lists ?? [];

        const itemResults = await Promise.all(
          lists.map(async (list) => {
            const itemsRes = await fetch(`/api/lists/${list.id}/items`, {
              headers,
            });
            const itemsJson = itemsRes.ok
              ? ((await itemsRes.json()) as { items: ListItem[] })
              : { items: [] };
            return {
              id: list.id,
              name: list.name,
              titles: (itemsJson.items ?? []).map((it) =>
                stubTitle(String(it.title_id), it.title_type),
              ),
            } satisfies ListSection;
          }),
        );

        let nextPrefs: LibraryPrefs = {
          statusFilter: "all",
          titleSort: "custom",
        };
        if (prefsRes.ok) {
          const p = await prefsRes.json();
          nextPrefs = {
            statusFilter:
              p.statusFilter === "watching" || p.statusFilter === "finished"
                ? p.statusFilter
                : "all",
            titleSort:
              p.titleSort === "asc" || p.titleSort === "desc"
                ? p.titleSort
                : "custom",
          };
        }

        const nextStatusMap: StatusMap = {};
        if (statusRes.ok) {
          const s = await statusRes.json();
          const rows = (s.statuses ?? s.items ?? []) as Array<{
            title_id: string;
            status: WatchStatus;
          }>;
          if (Array.isArray(rows)) {
            for (const row of rows) {
              if (row.status === "watching" || row.status === "finished") {
                nextStatusMap[row.title_id] = row.status;
              }
            }
          } else if (s.statuses && typeof s.statuses === "object") {
            Object.assign(nextStatusMap, s.statuses);
          }
        }

        let nextProviders: string[] = [];
        if (providersRes.ok) {
          const p = await providersRes.json();
          nextProviders = p.selectedIds ?? [];
        }

        let nextCountry = "MX";
        if (profileRes.ok) {
          const p = await profileRes.json();
          if (p.country_code) nextCountry = p.country_code;
        }

        if (cancelled) return;

        // Keep already-hydrated titles from previous enrich/session when IDs match.
        setSections((prev) => {
          if (!prev) return itemResults;
          const byId = new Map<string, UnifiedTitle>();
          for (const section of prev) {
            for (const title of section.titles) {
              if (title.name || title.poster) byId.set(String(title.id), title);
            }
          }
          return itemResults.map((section) => ({
            ...section,
            titles: section.titles.map(
              (stub) => byId.get(String(stub.id)) ?? stub,
            ),
          }));
        });
        setPrefs(nextPrefs);
        setStatusMap(nextStatusMap);
        setProviderIds(nextProviders);
        setCountry(nextCountry);

        writeLibraryCache(userId, {
          sections: itemResults,
          prefs: nextPrefs,
          statusMap: nextStatusMap,
          providerIds: nextProviders,
          country: nextCountry,
        });
      } catch (e) {
        if (!cancelled) {
          setError(e instanceof Error ? e.message : "error");
          if (!cached) setSections([]);
        }
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, isLoaded, isSignedIn, userId]);

  if (!isLoaded) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-muted-foreground">{t("common.loading")}</p>
      </main>
    );
  }

  if (!isSignedIn) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-muted-foreground">{t("common.signIn")}</p>
      </main>
    );
  }

  if (!sections) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <div className="space-y-4">
          <div className="h-8 w-48 animate-pulse rounded bg-white/10" />
          <div className="grid grid-cols-2 gap-3 md:grid-cols-3 lg:grid-cols-4">
            {Array.from({ length: 8 }).map((_, i) => (
              <div
                key={i}
                className="aspect-2/3 animate-pulse rounded-xl bg-white/8"
              />
            ))}
          </div>
        </div>
      </main>
    );
  }

  if (error && sections.length === 0) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-destructive">{error}</p>
      </main>
    );
  }

  const pendingTitleIds = sections.flatMap((s) =>
    s.titles.filter((t) => !t.name && !t.poster).map((t) => String(t.id)),
  );

  return (
    <main className="container mx-auto max-w-6xl px-4 py-10 sm:px-6">
      <LibraryContent
        sections={sections}
        userProviderIds={providerIds}
        statusMap={statusMap}
        prefs={prefs}
        pendingTitleIds={pendingTitleIds}
        userScope={userId ?? "anon"}
        country={country}
      />
    </main>
  );
}
