import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { useAuth } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { ListTitlesContent } from "@/components/list-titles-content";
import type { StatusMap, WatchStatus } from "@/types/library";
import type { UnifiedTitle } from "@/types/streaming";

type ListItem = { title_id: string; title_type: string };

export function ListDetailPage() {
  const { id } = useParams();
  const { t } = useTranslation();
  const { getToken, isLoaded, isSignedIn } = useAuth();
  const [listName, setListName] = useState("");
  const [titles, setTitles] = useState<UnifiedTitle[] | null>(null);
  const [providerIds, setProviderIds] = useState<string[]>([]);
  const [statusMap, setStatusMap] = useState<StatusMap>({});

  useEffect(() => {
    if (!isLoaded || !isSignedIn || !id) return;
    let cancelled = false;
    (async () => {
      const token = await getToken();
      const headers = { Authorization: `Bearer ${token}` };
      const [listsRes, itemsRes, statusRes, providersRes] = await Promise.all([
        fetch("/api/lists", { headers }),
        fetch(`/api/lists/${id}/items`, { headers }),
        fetch("/api/watch-status", { headers }),
        fetch("/api/profile/providers", { headers }),
      ]);
      if (cancelled) return;
      if (listsRes.ok) {
        const data = await listsRes.json();
        const list = (data.lists ?? []).find(
          (l: { id: string }) => l.id === id,
        );
        setListName(list?.name ?? t("lists.title"));
      }
      if (itemsRes.ok) {
        const data = await itemsRes.json();
        const items = (data.items ?? []) as ListItem[];
        const stubs: UnifiedTitle[] = items.map((it) => ({
          id: it.title_id,
          name: "",
          type: it.title_type === "series" ? "series" : "movie",
          sources: undefined,
        }));
        if (stubs.length) {
          const enrichRes = await fetch("/api/library/titles/enrich", {
            method: "POST",
            headers: { ...headers, "Content-Type": "application/json" },
            body: JSON.stringify({
              ids: stubs.map((s) => s.id),
              country: "MX",
            }),
          });
          if (enrichRes.ok) {
            const enriched = await enrichRes.json();
            const byId = new Map(
              (enriched.titles ?? []).map((x: UnifiedTitle) => {
                const id = String(x.id);
                return [id, { ...x, id }] as const;
              }),
            );
            setTitles(
              stubs.map((s) => (byId.get(String(s.id)) as UnifiedTitle) ?? s),
            );
          } else setTitles(stubs);
        } else setTitles([]);
      } else setTitles([]);
      if (statusRes.ok) {
        const s = await statusRes.json();
        const map: StatusMap = {};
        if (Array.isArray(s.statuses)) {
          for (const row of s.statuses as Array<{
            title_id: string;
            status: WatchStatus;
          }>) {
            map[row.title_id] = row.status;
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
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, id, isLoaded, isSignedIn, t]);

  if (!isLoaded || !titles) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-muted-foreground">{t("common.loading")}</p>
      </main>
    );
  }

  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <ListTitlesContent
        listId={id!}
        listName={listName}
        titles={titles}
        userProviderIds={providerIds}
        statusMap={statusMap}
      />
    </main>
  );
}
