import { useTranslation } from "react-i18next";
import i18n, { setLocale } from "@/i18n";

type Values = Record<string, string | number | boolean | null | undefined>;

function makeT(prefix?: string) {
  return (key: string, values?: Values) => {
    const full = prefix ? `${prefix}.${key}` : key;
    return i18n.t(full, values as Record<string, unknown>);
  };
}

export function useTranslations(namespace?: string) {
  useTranslation(); // subscribe to language changes
  return makeT(namespace);
}

export function useLocale(): string {
  const { i18n: i } = useTranslation();
  return i.language.startsWith("es") ? "es" : "en";
}

export async function getTranslations(arg?: {
  locale?: string;
  namespace?: string;
}) {
  if (arg?.locale === "es" || arg?.locale === "en") {
    setLocale(arg.locale);
  }
  return makeT(arg?.namespace);
}

export async function getLocale() {
  return i18n.language.startsWith("es") ? "es" : "en";
}

export function NextIntlClientProvider({
  children,
}: {
  children: React.ReactNode;
  locale?: string;
  messages?: unknown;
}) {
  return <>{children}</>;
}
