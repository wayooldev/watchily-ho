import { useEffect, useMemo, useState } from "react";
import { useParams } from "react-router-dom";
import { useAuth } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { Play } from "lucide-react";
import { BackButton } from "@/components/back-button";
import { TitleActions } from "@/components/title-actions";
import { StreamingLink } from "@/components/streaming-link";
import {
  dedupeSourcesByBrand,
  displayProviderName,
} from "@/lib/streaming/providers";
import type { StreamingSource, UnifiedTitle } from "@/types/streaming";
import { usablePosterUrl } from "@/lib/streaming/hydrate";
import { TbBrandDisney, TbBrandHbo, TbBrandNetflix } from "react-icons/tb";
import { SiAppletv, SiCrunchyroll, SiParamountplus } from "react-icons/si";
import { PrimeVideoIcon } from "@/components/icons/prime-video";

type IconComponent = React.ComponentType<{
  className?: string;
  style?: React.CSSProperties;
}>;

const PLATFORMS: [RegExp, { Icon: IconComponent; color: string }][] = [
  [/netflix/i, { Icon: TbBrandNetflix, color: "#E50914" }],
  [/disney/i, { Icon: TbBrandDisney, color: "#113CCF" }],
  [/\b(hbo|max)\b/i, { Icon: TbBrandHbo, color: "#B535F6" }],
  [/\b(prime|amazon)\b/i, { Icon: PrimeVideoIcon, color: "#00A8E1" }],
  [/apple/i, { Icon: SiAppletv, color: "#FFFFFF" }],
  [/crunchyroll/i, { Icon: SiCrunchyroll, color: "#F47521" }],
  [/paramount/i, { Icon: SiParamountplus, color: "#0064FF" }],
];

function getPlatformDef(name: string | null | undefined) {
  if (!name) return null;
  for (const [re, def] of PLATFORMS) {
    if (re.test(name)) return def;
  }
  return null;
}

function SourceCard({
  source,
  labels,
}: {
  source: StreamingSource;
  labels: { included: string; rent: string; buy: string; free: string };
}) {
  const def = getPlatformDef(source.providerName);
  const typeLabel =
    source.type === "sub"
      ? labels.included
      : source.type === "rent"
        ? labels.rent
        : source.type === "buy"
          ? labels.buy
          : labels.free;

  return (
    <StreamingLink
      source={source}
      className="group flex items-center gap-3 rounded-xl border border-white/10 bg-card/60 px-4 py-3 transition-all duration-200 hover:border-primary/50 hover:bg-primary/10"
    >
      {def ? (
        <def.Icon
          className="size-6 shrink-0 transition-transform duration-200 group-hover:scale-110"
          style={{ color: def.color }}
        />
      ) : (
        <span className="flex size-6 shrink-0 items-center justify-center rounded bg-white/20 text-[10px]">
          {(source.providerName || "?").slice(0, 1)}
        </span>
      )}
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-medium">
          {displayProviderName(source.providerName || "Unknown")}
        </p>
        <p className="text-xs text-muted-foreground">
          {typeLabel}
          {source.quality ? ` · ${source.quality}` : ""}
          {source.price != null ? ` · $${source.price}` : ""}
        </p>
      </div>
      {source.url ? (
        <Play className="size-4 shrink-0 fill-current opacity-70" />
      ) : null}
    </StreamingLink>
  );
}

export function TitlePage() {
  const { id } = useParams();
  const { t } = useTranslation();
  const { getToken, isLoaded, isSignedIn } = useAuth();
  const [title, setTitle] = useState<UnifiedTitle | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [posterLoaded, setPosterLoaded] = useState(false);
  const [posterFailed, setPosterFailed] = useState(false);

  useEffect(() => {
    if (!isLoaded) return;
    if (!isSignedIn || !id) {
      setError(isSignedIn ? "missing" : "auth");
      return;
    }
    let cancelled = false;
    setTitle(null);
    setError(null);
    setPosterLoaded(false);
    setPosterFailed(false);
    (async () => {
      try {
        const token = await getToken();
        const res = await fetch(`/api/titles/${encodeURIComponent(id)}`, {
          headers: { Authorization: `Bearer ${token}` },
        });
        if (!res.ok) {
          let message = "details";
          try {
            const body = (await res.json()) as { error?: string };
            if (body?.error) message = body.error;
          } catch {
            // ignore non-JSON error bodies
          }
          throw new Error(message);
        }
        const data = (await res.json()) as UnifiedTitle;
        if (!cancelled) {
          setTitle({
            ...data,
            id: String(data.id ?? id),
            name: data.name || "",
            type: data.type === "series" ? "series" : "movie",
            sources: Array.isArray(data.sources) ? data.sources : undefined,
          });
        }
      } catch (e) {
        if (!cancelled) {
          const raw = e instanceof Error ? e.message : "error";
          // Never dump raw JSON into the UI.
          if (raw.includes("details failed") || raw === "details") {
            setError("details");
          } else if (raw.startsWith("{")) {
            setError("details");
          } else {
            setError(raw);
          }
        }
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, id, isLoaded, isSignedIn]);

  const sources = useMemo(
    () => (title?.sources ? dedupeSourcesByBrand(title.sources) : []),
    [title],
  );

  if (!isLoaded || (!title && !error)) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <div className="mb-4 h-8 w-24 animate-pulse rounded bg-white/10" />
        <div className="grid gap-8 md:grid-cols-[240px_1fr]">
          <div className="aspect-2/3 animate-pulse rounded-xl bg-white/10" />
          <div className="space-y-4">
            <div className="h-10 w-2/3 animate-pulse rounded bg-white/10" />
            <div className="h-24 w-full animate-pulse rounded bg-white/8" />
            <div className="h-10 w-40 animate-pulse rounded bg-white/10" />
          </div>
        </div>
      </main>
    );
  }

  if (error === "auth") {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <BackButton />
        <p className="mt-6 text-muted-foreground">{t("common.signIn")}</p>
      </main>
    );
  }

  if (error || !title) {
    const message =
      error === "details"
        ? t("title.loadFailed", {
            defaultValue:
              "Couldn’t load this title right now. Try again in a moment.",
          })
        : error && error !== "missing"
          ? error
          : t("title.notFound");
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <BackButton />
        <p className="mt-6 text-destructive">{message}</p>
      </main>
    );
  }

  const posterUrl = usablePosterUrl(title.poster);
  const labels = {
    included: t("common.included", { defaultValue: "Included" }),
    rent: t("common.rent", { defaultValue: "Rent" }),
    buy: t("common.buy", { defaultValue: "Buy" }),
    free: t("common.free", { defaultValue: "Free" }),
  };

  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <BackButton />
      <div className="mt-4 grid gap-8 md:grid-cols-[240px_1fr]">
        <div className="relative aspect-2/3 overflow-hidden rounded-xl border border-white/10 bg-muted">
          {!posterLoaded && !posterFailed ? (
            <div className="absolute inset-0 animate-pulse bg-white/10" />
          ) : null}
          {posterUrl && !posterFailed ? (
            <img
              src={posterUrl}
              alt={title.name}
              className="h-full w-full object-cover"
              onLoad={(event) => {
                if (event.currentTarget.naturalWidth > 0) {
                  setPosterLoaded(true);
                }
              }}
              onError={() => {
                setPosterFailed(true);
                setPosterLoaded(true);
              }}
            />
          ) : (
            <div className="flex h-full w-full items-center justify-center text-3xl font-bold text-muted-foreground">
              {(title.name || "?").slice(0, 2)}
            </div>
          )}
        </div>

        <div>
          <div className="flex flex-wrap items-center gap-2">
            <span className="rounded bg-primary/20 px-2 py-0.5 text-xs font-semibold text-primary">
              {title.type === "series" ? t("common.series") : t("common.movie")}
            </span>
            {title.year != null ? (
              <span className="text-sm text-muted-foreground">
                {title.year}
              </span>
            ) : null}
          </div>
          <h1 className="mt-2 text-3xl font-bold tracking-tight">
            {title.name || t("title.notFound")}
          </h1>
          {title.overview ? (
            <p className="mt-4 text-muted-foreground">{title.overview}</p>
          ) : null}

          <div className="mt-6">
            <TitleActions
              titleId={String(title.id)}
              titleType={title.type === "movie" ? "movie" : "series"}
              titleName={title.name || ""}
            />
          </div>

          {sources.length > 0 ? (
            <div className="mt-8 space-y-3">
              <h2 className="text-sm font-semibold uppercase tracking-wide text-muted-foreground">
                {t("common.watchNow", { defaultValue: "Watch now" })}
              </h2>
              <div className="grid gap-2 sm:grid-cols-2">
                {sources.map((source, index) => (
                  <SourceCard
                    key={`${source.providerId}-${source.type}-${index}`}
                    source={source}
                    labels={labels}
                  />
                ))}
              </div>
            </div>
          ) : null}
        </div>
      </div>
    </main>
  );
}
