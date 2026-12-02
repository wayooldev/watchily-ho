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

function stubTitle(id: string, titleType: string): UnifiedTitle {
  return {
    id,
    name: "",
    type: titleType === "series" ? "series" : "movie",
    sources: undefined,
  };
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
    if (!isLoaded || !isSignedIn) return;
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

        const sectionsBuilt: ListSection[] = [];
        for (const list of lists) {
          const itemsRes = await fetch(`/api/lists/${list.id}/items`, {
            headers,
          });
          const itemsJson = itemsRes.ok
            ? ((await itemsRes.json()) as { items: ListItem[] })
            : { items: [] };
          sectionsBuilt.push({
            id: list.id,
            name: list.name,
            titles: (itemsJson.items ?? []).map((it) =>
              stubTitle(it.title_id, it.title_type),
            ),
          });
        }

        if (prefsRes.ok) {
          const p = await prefsRes.json();
          setPrefs({
            statusFilter:
              p.statusFilter === "watching" || p.statusFilter === "finished"
                ? p.statusFilter
                : "all",
            titleSort:
              p.titleSort === "asc" || p.titleSort === "desc"
                ? p.titleSort
                : "custom",
          });
        }

        if (statusRes.ok) {
          const s = await statusRes.json();
          const map: StatusMap = {};
          const rows = (s.statuses ?? s.items ?? []) as Array<{
            title_id: string;
            status: WatchStatus;
          }>;
          if (Array.isArray(rows)) {
            for (const row of rows) {
              if (row.status === "watching" || row.status === "finished") {
                map[row.title_id] = row.status;
              }
            }
          } else if (s.statuses && typeof s.statuses === "object") {
            Object.assign(map, s.statuses);
          }
          setStatusMap(map);
        }

        if (providersRes.ok) {
          const p = await providersRes.json();
          setProviderIds(p.selectedIds ?? []);
        }
        if (profileRes.ok) {
          const p = await profileRes.json();
          if (p.country_code) setCountry(p.country_code);
        }

        if (!cancelled) setSections(sectionsBuilt);
      } catch (e) {
        if (!cancelled) {
          setError(e instanceof Error ? e.message : "error");
          setSections([]);
        }
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, isLoaded, isSignedIn]);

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
        <p className="text-muted-foreground">{t("common.loading")}</p>
      </main>
    );
  }

  if (error) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-destructive">{error}</p>
      </main>
    );
  }

  const pendingTitleIds = sections.flatMap((s) =>
    s.titles.filter((t) => !t.name).map((t) => t.id),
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
