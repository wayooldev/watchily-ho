import { useEffect, useState } from "react";
import { useAuth } from "@clerk/react";
import { useParams } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { apiFetch } from "@/lib/api";

export function TitlePage() {
  const { id } = useParams();
  const { t } = useTranslation();
  const { getToken } = useAuth();
  const [details, setDetails] = useState<Record<string, unknown> | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!id) return;
    let cancelled = false;
    (async () => {
      try {
        const token = await getToken();
        const data = await apiFetch<Record<string, unknown>>(
          `/api/titles/${id}`,
          { token },
        );
        if (!cancelled) setDetails(data);
      } catch (e) {
        if (!cancelled) setError(e instanceof Error ? e.message : "error");
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, id]);

  const title = (details?.title as string) || (details?.name as string) || id;

  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold">{title}</h1>
      {error ? <p className="mt-4 text-sm text-destructive">{error}</p> : null}
      {details ? (
        <pre className="mt-6 overflow-auto rounded border border-white/10 bg-black/30 p-4 text-xs">
          {JSON.stringify(details, null, 2)}
        </pre>
      ) : (
        <p className="mt-6 text-muted-foreground">{t("common.loading")}</p>
      )}
    </main>
  );
}
