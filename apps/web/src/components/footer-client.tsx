import { useTranslations } from "next-intl";

export function FooterClient() {
  const currentYear = new Date().getFullYear();
  const t = useTranslations("common");

  return (
    <footer className="mt-auto border-t border-white/8">
      <div className="container mx-auto max-w-6xl px-4 py-6 sm:px-6">
        <p
          className="text-right text-sm text-muted-foreground"
          aria-label={t("home")}
        >
          © {currentYear} Watchily
        </p>
      </div>
    </footer>
  );
}
