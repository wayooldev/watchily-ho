import { useEffect, useState } from "react";
import { useAuth } from "@clerk/react";
import { Link } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { apiFetch } from "@/lib/api";

type ListRow = {
  id: string;
  name: string;
  item_count: number;
};

export function LibraryPage() {
  const { t } = useTranslation();
  const { getToken, isSignedIn } = useAuth();
  const [lists, setLists] = useState<ListRow[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isSignedIn) return;
    let cancelled = false;
    (async () => {
      try {
        const token = await getToken();
        const data = await apiFetch<{ lists: ListRow[] }>("/api/lists", {
          token,
        });
        if (!cancelled) setLists(data.lists ?? []);
      } catch (e) {
        if (!cancelled) setError(e instanceof Error ? e.message : "error");
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, isSignedIn]);

  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold">{t("common.myLibrary")}</h1>
      {error ? <p className="mt-4 text-sm text-destructive">{error}</p> : null}
      <ul className="mt-6 grid gap-3 sm:grid-cols-2">
        {lists.map((list) => (
          <li key={list.id}>
            <Link
              to={`/lists/${list.id}`}
              className="block rounded-lg border border-white/10 bg-card/40 px-4 py-3 hover:border-primary/40"
            >
              <div className="font-medium">{list.name}</div>
              <div className="text-sm text-muted-foreground">
                {list.item_count} {t("common.titles")}
              </div>
            </Link>
          </li>
        ))}
      </ul>
      {!error && lists.length === 0 ? (
        <p className="mt-6 text-muted-foreground">{t("common.loading")}</p>
      ) : null}
    </main>
  );
}
