import { useEffect, useState } from "react";
import { useAuth } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { PopularInfiniteGrid } from "@/components/popular-infinite-grid";
import { ProviderFilterBar } from "@/components/provider-filter-bar";
import { useProviderFilter } from "@/hooks/use-provider-filter";

export function PopularPage() {
  const { t } = useTranslation();
  const { getToken, isLoaded, isSignedIn, userId } = useAuth();
  const [providerIds, setProviderIds] = useState<string[]>([]);
  const [country, setCountry] = useState("MX");
  const [ready, setReady] = useState(false);
  const { activeIds, activeCount, totalCount, toggle, setAll } =
    useProviderFilter(providerIds);

  useEffect(() => {
    if (!isLoaded) return;
    if (!isSignedIn) {
      setReady(true);
      return;
    }
    let cancelled = false;
    (async () => {
      const token = await getToken();
      const headers = { Authorization: `Bearer ${token}` };
      const [providersRes, profileRes] = await Promise.all([
        fetch("/api/profile/providers", { headers }),
        fetch("/api/profile", { headers }),
      ]);
      if (!cancelled && providersRes.ok) {
        const p = await providersRes.json();
        setProviderIds(p.selectedIds ?? []);
      }
      if (!cancelled && profileRes.ok) {
        const p = await profileRes.json();
        if (p.country_code) setCountry(p.country_code);
      }
      if (!cancelled) setReady(true);
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, isLoaded, isSignedIn]);

  if (!isLoaded || !ready) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-muted-foreground">{t("common.loading")}</p>
      </main>
    );
  }

  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <h1 className="mb-4 text-2xl font-bold">{t("common.home")}</h1>
      <ProviderFilterBar
        userProviderIds={providerIds}
        activeIds={activeIds}
        activeCount={activeCount}
        totalCount={totalCount}
        onToggle={toggle}
        onSelectAll={() => setAll()}
      />
      <div className="mt-6">
        <PopularInfiniteGrid
          initialTitles={[]}
          initialPage={1}
          initialHasMore={true}
          userProviderIds={providerIds}
          activeIds={activeIds}
          userScope={userId ?? null}
          country={country}
        />
      </div>
    </main>
  );
}
