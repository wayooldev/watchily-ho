import { useEffect, useState } from "react";
import { useAuth, useUser } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { SettingsForm } from "@/components/settings-form";
import { PushToggle } from "@/components/pwa/push-toggle";

export function SettingsPage() {
  const { t } = useTranslation();
  const { getToken, isLoaded, isSignedIn } = useAuth();
  const { user } = useUser();
  const [country, setCountry] = useState("MX");
  const [providerIds, setProviderIds] = useState<string[]>([]);
  const [email, setEmail] = useState("—");
  const [ready, setReady] = useState(false);

  useEffect(() => {
    if (!isLoaded || !isSignedIn) {
      setReady(isLoaded);
      return;
    }
    let cancelled = false;
    (async () => {
      const token = await getToken();
      const headers = { Authorization: `Bearer ${token}` };
      const [profileRes, providersRes] = await Promise.all([
        fetch("/api/profile", { headers }),
        fetch("/api/profile/providers", { headers }),
      ]);
      if (!cancelled && profileRes.ok) {
        const p = await profileRes.json();
        setCountry(p.country_code || "MX");
        setEmail(p.email || user?.primaryEmailAddress?.emailAddress || "—");
      }
      if (!cancelled && providersRes.ok) {
        const p = await providersRes.json();
        setProviderIds(p.selectedIds ?? []);
      }
      if (!cancelled) setReady(true);
    })();
    return () => {
      cancelled = true;
    };
  }, [getToken, isLoaded, isSignedIn, user]);

  if (!isLoaded || !ready) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-10 sm:px-6">
        <p className="text-muted-foreground">{t("common.loading")}</p>
      </main>
    );
  }

  if (!isSignedIn) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-10 sm:px-6">
        <p className="text-muted-foreground">{t("common.signIn")}</p>
      </main>
    );
  }

  const needsOnboarding = providerIds.length === 0;

  return (
    <main className="container mx-auto max-w-6xl px-4 py-10 sm:px-6">
      <h1 className="text-center text-2xl font-bold tracking-tight">
        {t("settings.title")}
      </h1>
      <div className="mt-6 space-y-6 rounded-xl border border-border bg-card p-6 shadow-sm">
        <div>
          <p className="text-sm text-muted-foreground">{t("settings.email")}</p>
          <p className="font-medium">{email}</p>
        </div>
        <SettingsForm
          initialCountry={country}
          initialProviderIds={providerIds}
          redirectOnSave={needsOnboarding}
        />
        <PushToggle />
      </div>
    </main>
  );
}
