import { useTranslation } from "react-i18next";
import { setLocale } from "@/i18n";

export function SettingsPage() {
  const { t, i18n } = useTranslation();
  const locale = i18n.language.startsWith("es") ? "es" : "en";
  return (
    <main className="container mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold">{t("common.settings")}</h1>
      <div className="mt-6 space-y-3">
        <p className="text-sm text-muted-foreground">{t("common.language")}</p>
        <div className="flex gap-2">
          <button
            type="button"
            className={`rounded px-3 py-1.5 ${locale === "en" ? "bg-primary text-primary-foreground" : "border border-white/10"}`}
            onClick={() => setLocale("en")}
          >
            {t("common.english")}
          </button>
          <button
            type="button"
            className={`rounded px-3 py-1.5 ${locale === "es" ? "bg-primary text-primary-foreground" : "border border-white/10"}`}
            onClick={() => setLocale("es")}
          >
            {t("common.spanish")}
          </button>
        </div>
      </div>
    </main>
  );
}
