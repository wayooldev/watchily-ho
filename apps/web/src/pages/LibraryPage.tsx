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
import {
  isLibraryTitleHydrated,
  needsLibraryEnrich,
  usablePosterUrl,
} from "@/lib/streaming/hydrate";

type BootListItem = {
  id: string;
  title_id: string;
  title_type: string;
  position: number;
};

type BootList = {
  id: string;
  name: string;
  position: number;
  item_count: number;
  items: BootListItem[];
};

type LibraryBootResponse = {
  country?: string;
  prefs?: { statusFilter?: string; titleSort?: string };
  lists?: BootList[];
  statuses?:
    | Record<string, string>
    | Array<{ title_id: string; status: string }>;
  selectedProviders?: string[];
  titles?: Record<string, UnifiedTitle>;
};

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

function mergeHydratedTitles(
  sections: ListSection[],
  previous: ListSection[] | null | undefined,
  titlesById?: Record<string, UnifiedTitle> | null,
): ListSection[] {
  const byId = new Map<string, UnifiedTitle>();
  if (previous) {
    for (const section of previous) {
      for (const title of section.titles) {
        if (isLibraryTitleHydrated(title)) byId.set(String(title.id), title);
      }
    }
  }
  if (titlesById) {
    for (const [id, title] of Object.entries(titlesById)) {
      if (title && isLibraryTitleHydrated(title)) {
        byId.set(String(id), { ...title, id: String(title.id ?? id) });
      }
    }
  }
  return sections.map((section) => ({
    ...section,
    titles: section.titles.map((stub) => byId.get(String(stub.id)) ?? stub),
  }));
}

function parseStatusMap(raw: LibraryBootResponse["statuses"]): StatusMap {
  const next: StatusMap = {};
  if (!raw) return next;
  if (Array.isArray(raw)) {
    for (const row of raw) {
      if (row.status === "watching" || row.status === "finished") {
        next[row.title_id] = row.status as WatchStatus;
      }
    }
    return next;
  }
  for (const [id, status] of Object.entries(raw)) {
    if (status === "watching" || status === "finished") {
      next[id] = status;
    }
  }
  return next;
}

function prefetchPosters(sections: ListSection[], limit = 16) {
  if (typeof window === "undefined") return;
  let count = 0;
  for (const section of sections) {
    for (const title of section.titles) {
      const url = usablePosterUrl(title.poster);
      if (!url) continue;
      const img = new window.Image();
      img.decoding = "async";
      img.src = url;
      count += 1;
      if (count >= limit) return;
    }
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
      prefetchPosters(cached.sections);
    }

    let cancelled = false;
    (async () => {
      try {
        const token = await getToken();
        const headers = { Authorization: `Bearer ${token}` };
        const bootRes = await fetch("/api/library/boot", { headers });
        if (!bootRes.ok) throw new Error(await bootRes.text());
        const boot = (await bootRes.json()) as LibraryBootResponse;

        const lists = boot.lists ?? [];
        const titlesById = boot.titles ?? {};
        const stubSections: ListSection[] = lists.map((list) => ({
          id: list.id,
          name: list.name,
          titles: (list.items ?? []).map((it) =>
            stubTitle(String(it.title_id), it.title_type),
          ),
        }));

        const nextSections = mergeHydratedTitles(
          stubSections,
          cached?.sections,
          titlesById,
        );
        const nextPrefs: LibraryPrefs = {
          statusFilter:
            boot.prefs?.statusFilter === "watching" ||
            boot.prefs?.statusFilter === "finished"
              ? boot.prefs.statusFilter
              : "all",
          titleSort:
            boot.prefs?.titleSort === "asc" || boot.prefs?.titleSort === "desc"
              ? boot.prefs.titleSort
              : "custom",
        };
        const nextStatusMap = parseStatusMap(boot.statuses);
        const nextProviders = boot.selectedProviders ?? [];
        const nextCountry = boot.country || "MX";

        if (cancelled) return;

        setSections(nextSections);
        setPrefs(nextPrefs);
        setStatusMap(nextStatusMap);
        setProviderIds(nextProviders);
        setCountry(nextCountry);
        prefetchPosters(nextSections);
        writeLibraryCache(userId, {
          sections: nextSections,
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
    s.titles.filter((t) => needsLibraryEnrich(t)).map((t) => String(t.id)),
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
