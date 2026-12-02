import { useEffect, useState } from "react";
import { useAuth } from "@clerk/react";
import { Link, useParams } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { apiFetch } from "@/lib/api";

type Item = {
  id: string;
  title_id: string;
  title_type: string;
  position: number;
};

export function ListDetailPage() {
  const { id } = useParams();
  const { t } = useTranslation();
  const { getToken } = useAuth();
  const [items, setItems] = useState<Item[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    let cancelled = false;
    (async () => {
      try {
        const token = await getToken();
        const data = await apiFetch<{ items: Item[] }>(
          `/api/lists/${id}/items`,
          { token },
        );
        if (!cancelled) setItems(data.items ?? []);
      } catch (e) {
        if (!cancelled) setError(e instanceof Error ? e.message : "error");
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, id]);

  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <Link to="/lists" className="text-sm text-muted-foreground">
        ← {t("common.back")}
      </Link>
      <h1 className="mt-2 text-2xl font-bold">{t("common.lists")}</h1>
      {error ? <p className="mt-4 text-sm text-destructive">{error}</p> : null}
      <ul className="mt-6 space-y-2">
        {items.map((item) => (
          <li key={item.id}>
            <Link
              className="text-primary underline"
              to={`/title/${item.title_id}`}
            >
              {item.title_id} ({item.title_type})
            </Link>
          </li>
        ))}
      </ul>
    </main>
  );
}
