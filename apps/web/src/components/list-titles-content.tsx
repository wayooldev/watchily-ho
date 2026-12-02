"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { useTranslations } from "next-intl";
import { Link } from "@/i18n/routing";
import { TitleTile } from "@/components/title-tile";
import { ProviderFilterBar } from "@/components/provider-filter-bar";
import { ListActions } from "@/components/list-actions";
import { Button } from "@/components/ui/button";
import { useProviderFilter } from "@/hooks/use-provider-filter";
import { useBatchedInteractionState } from "@/hooks/use-batched-interaction-state";
import { useAuthScope } from "@/components/app-providers";
import { filterTitlesByUserProviders } from "@/lib/streaming/providers";
import type { StatusMap, WatchStatus } from "@/types/library";
import type { UnifiedTitle } from "@/types/streaming";

type Props = {
  listId: string;
  listName: string;
  titles: UnifiedTitle[];
  userProviderIds: string[];
  statusMap: StatusMap;
  filterType?: string;
};

export function ListTitlesContent({
  listId,
  listName,
  titles,
  userProviderIds,
  statusMap: initialStatusMap,
  filterType,
}: Props) {
  const t = useTranslations("common");
  const errors = useTranslations("errors");
  const router = useRouter();
  const authScope = useAuthScope();
  const [statusMap, setStatusMap] = useState<StatusMap>(initialStatusMap);
  const { activeIds, activeCount, totalCount, toggle, setAll } =
    useProviderFilter(userProviderIds);
  const titleIds = useMemo(() => titles.map((title) => title.id), [titles]);
  const interaction = useBatchedInteractionState({
    titleIds,
    userId: authScope,
    initialStatuses: initialStatusMap,
    initialStatusIds: titleIds,
  });

  useEffect(() => {
    setStatusMap(initialStatusMap);
  }, [initialStatusMap]);

  const handleStatusChange = useCallback(
    (titleId: string, status: WatchStatus | null) => {
      setStatusMap((prev) => {
        const next = { ...prev };
        if (status === null) delete next[titleId];
        else next[titleId] = status;
        return next;
      });
    },
    [],
  );

  const visible = useMemo(() => {
    if (activeIds.length === 0) return [];
    return titles.flatMap((title) => {
      // Keep stubs visible until enrich fills sources
      if (title.sources === undefined) return [title];
      return filterTitlesByUserProviders([title], activeIds);
    });
  }, [titles, activeIds]);

  return (
    <>
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">{listName}</h1>
          <p className="text-muted-foreground">
            {visible.length} {visible.length === 1 ? t("title") : t("titles")}
            {activeCount < totalCount && totalCount > 0 ? (
              <span className="ml-1.5 text-foreground/45">
                (filtered · {activeCount}/{totalCount} {t("platforms")})
              </span>
            ) : null}
          </p>
        </div>
        <ListActions listId={listId} listName={listName} />
      </div>

      <ProviderFilterBar
        userProviderIds={userProviderIds}
        activeIds={activeIds}
        activeCount={activeCount}
        totalCount={totalCount}
        onToggle={toggle}
        onSelectAll={setAll}
      />

      <div className="mb-4 flex gap-2">
        <Link href={`/lists/${listId}`}>
          <Button variant={!filterType ? "default" : "outline"} size="sm">
            {t("all")}
          </Button>
        </Link>
        <Link href={`/lists/${listId}?type=movie`}>
          <Button
            variant={filterType === "movie" ? "default" : "outline"}
            size="sm"
          >
            {t("movies")}
          </Button>
        </Link>
        <Link href={`/lists/${listId}?type=series`}>
          <Button
            variant={filterType === "series" ? "default" : "outline"}
            size="sm"
          >
            {t("series")}
          </Button>
        </Link>
      </div>

      {interaction.isError ? (
        <div
          className="mb-4 flex items-center justify-between gap-3 rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2 text-sm"
          role="alert"
        >
          <span>{errors("somethingWentWrong")}</span>
          <Button
            variant="outline"
            size="sm"
            onClick={() => void interaction.retry()}
          >
            {errors("retry")}
          </Button>
        </div>
      ) : null}

      {visible.length === 0 ? (
        <div className="rounded-xl border border-white/8 bg-card/30 py-10 text-center">
          <p className="text-muted-foreground">
            {activeCount === 0 ? t("enablePlatform") : t("noResults")}
          </p>
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4">
          {visible.map((title) => (
            <TitleTile
              key={title.id}
              title={title}
              watchStatus={statusMap[title.id] ?? null}
              showWatchStatus
              onWatchStatusChange={handleStatusChange}
              onListsChange={() => router.refresh()}
              listIds={interaction.membershipFor(title.id) ?? []}
              membershipKnown={interaction.membershipKnown(title.id)}
              interactionStateShared={interaction.isShared}
              interactionLoading={interaction.isLoading}
            />
          ))}
        </div>
      )}
    </>
  );
}
