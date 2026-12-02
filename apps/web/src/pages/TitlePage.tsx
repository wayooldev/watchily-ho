import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { useAuth } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { TitleTile } from "@/components/title-tile";
import { TitleActions } from "@/components/title-actions";
import type { UnifiedTitle } from "@/types/streaming";

export function TitlePage() {
  const { id } = useParams();
  const { t } = useTranslation();
  const { getToken, isLoaded, isSignedIn } = useAuth();
  const [title, setTitle] = useState<UnifiedTitle | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isLoaded || !isSignedIn || !id) return;
    let cancelled = false;
    (async () => {
      try {
        const token = await getToken();
        const res = await fetch(`/api/titles/${id}`, {
          headers: { Authorization: `Bearer ${token}` },
        });
        if (!res.ok) throw new Error(await res.text());
        const data = (await res.json()) as UnifiedTitle;
        if (!cancelled) setTitle(data);
      } catch (e) {
        if (!cancelled) setError(e instanceof Error ? e.message : "error");
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, id, isLoaded, isSignedIn]);

  if (!isLoaded || (!title && !error)) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-muted-foreground">{t("common.loading")}</p>
      </main>
    );
  }
  if (error || !title) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-destructive">{error || t("title.notFound")}</p>
      </main>
    );
  }
  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <div className="grid gap-8 md:grid-cols-[240px_1fr]">
        <TitleTile title={title} />
        <div>
          <h1 className="text-3xl font-bold">{title.name}</h1>
          {title.overview ? (
            <p className="mt-4 text-muted-foreground">{title.overview}</p>
          ) : null}
          <div className="mt-6">
            <TitleActions
              titleId={title.id}
              titleType={title.type === "movie" ? "movie" : "series"}
              titleName={title.name}
            />
          </div>
        </div>
      </div>
    </main>
  );
}
