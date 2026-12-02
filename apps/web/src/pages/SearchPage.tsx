import { useState } from "react";
import type { FormEvent } from "react";
import { useAuth } from "@clerk/react";
import { Link } from "react-router-dom";
import { useTranslation } from "react-i18next";
import { apiFetch } from "@/lib/api";

type Title = { id: string; title: string; type: string; posterUrl?: string };

export function SearchPage() {
  const { t } = useTranslation();
  const { getToken } = useAuth();
  const [q, setQ] = useState("");
  const [titles, setTitles] = useState<Title[]>([]);
  const [error, setError] = useState<string | null>(null);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    try {
      const token = await getToken();
      const data = await apiFetch<{ titles: Title[] }>(
        `/api/titles/search?q=${encodeURIComponent(q)}`,
        { token },
      );
      setTitles(data.titles ?? []);
    } catch (err) {
      setError(err instanceof Error ? err.message : "error");
    }
  }

  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold">{t("common.search")}</h1>
      <form role="search" onSubmit={onSubmit} className="mt-4 flex gap-2">
        <input
          className="flex-1 rounded border border-white/10 bg-black/30 px-3 py-2"
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder={t("common.search")}
          aria-label={t("common.search")}
        />
        <button
          type="submit"
          className="rounded bg-primary px-4 py-2 text-primary-foreground"
        >
          {t("common.search")}
        </button>
      </form>
      {error ? <p className="mt-4 text-sm text-destructive">{error}</p> : null}
      <ul className="mt-6 grid grid-cols-2 gap-3 sm:grid-cols-4 md:grid-cols-6">
        {titles.map((title) => (
          <li key={title.id}>
            <Link to={`/title/${title.id}`} className="block">
              {title.posterUrl ? (
                <img
                  src={title.posterUrl}
                  alt=""
                  className="aspect-[2/3] w-full rounded object-cover"
                />
              ) : (
                <div className="aspect-[2/3] rounded bg-white/5" />
              )}
              <div className="mt-1 line-clamp-2 text-sm">{title.title}</div>
            </Link>
          </li>
        ))}
      </ul>
    </main>
  );
}
