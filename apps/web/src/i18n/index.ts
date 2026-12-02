import i18n from "i18next";
import { initReactI18next } from "react-i18next";
import en from "./en.json";
import es from "./es.json";

void i18n.use(initReactI18next).init({
  resources: {
    en: { translation: en },
    es: { translation: es },
  },
  lng: localStorage.getItem("watchily.locale") ?? "en",
  fallbackLng: "en",
  interpolation: { escapeValue: false },
});

export default i18n;

export function setLocale(locale: "en" | "es") {
  localStorage.setItem("watchily.locale", locale);
  void i18n.changeLanguage(locale);
}
