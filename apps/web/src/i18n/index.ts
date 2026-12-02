import i18n from "i18next";
import { initReactI18next } from "react-i18next";
import en from "./en.json";
import es from "./es.json";

void i18n.use(initReactI18next).init({
  resources: {
    en: { translation: en },
    es: { translation: es },
  },
  lng:
    (typeof localStorage !== "undefined"
      ? localStorage.getItem("watchily.locale")
      : null) ?? "en",
  fallbackLng: "en",
  // Match next-intl message placeholders: "Results for “{query}”"
  interpolation: {
    escapeValue: false,
    prefix: "{",
    suffix: "}",
  },
});

export default i18n;

export function setLocale(locale: "en" | "es") {
  if (typeof localStorage !== "undefined") {
    localStorage.setItem("watchily.locale", locale);
  }
  void i18n.changeLanguage(locale);
}
