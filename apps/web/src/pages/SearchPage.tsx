import { useEffect, useState } from "react";
import { useAuth } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { SearchContent } from "@/components/search-content";

export function SearchPage() {
  const { t } = useTranslation();
  const { getToken, isLoaded, isSignedIn, userId } = useAuth();
  const [providerIds, setProviderIds] = useState<string[] | null>(null);
  const [country, setCountry] = useState("MX");

  useEffect(() => {
    if (!isLoaded) return;
    if (!isSignedIn) {
      setProviderIds([]);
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
      } else if (!cancelled) {
        setProviderIds([]);
      }
      if (!cancelled && profileRes.ok) {
        const p = await profileRes.json();
        if (p.country_code) setCountry(p.country_code);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, isLoaded, isSignedIn]);

  if (!isLoaded || providerIds === null) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <p className="text-muted-foreground">{t("common.loading")}</p>
      </main>
    );
  }

  return (
    <SearchContent
      initialTitles={[]}
      initialPage={1}
      initialHasMore={true}
      userProviderIds={providerIds}
      userScope={userId ?? null}
      country={country}
    />
  );
}
