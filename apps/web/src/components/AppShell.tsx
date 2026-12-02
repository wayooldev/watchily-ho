import { Link, NavLink, Outlet } from "react-router-dom";
import { Show, SignInButton, UserButton } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { setLocale } from "@/i18n";

export function AppShell() {
  const { t, i18n } = useTranslation();
  const locale = i18n.language.startsWith("es") ? "es" : "en";

  return (
    <div className="dark min-h-screen text-foreground">
      <header className="border-b border-white/6">
        <div className="container mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-4 sm:px-6">
          <Link to="/" className="text-lg font-bold tracking-tight">
            Watchily
          </Link>
          <nav className="flex items-center gap-3 text-sm">
            <NavLink className="opacity-80 hover:opacity-100" to="/library">
              {t("common.myLibrary")}
            </NavLink>
            <NavLink className="opacity-80 hover:opacity-100" to="/search">
              {t("common.search")}
            </NavLink>
            <NavLink className="opacity-80 hover:opacity-100" to="/lists">
              {t("common.lists")}
            </NavLink>
            <NavLink className="opacity-80 hover:opacity-100" to="/settings">
              {t("common.settings")}
            </NavLink>
            <button
              type="button"
              className="rounded border border-white/10 px-2 py-1 text-xs"
              onClick={() => setLocale(locale === "en" ? "es" : "en")}
            >
              {locale === "en" ? t("common.spanish") : t("common.english")}
            </button>
            <Show when="signed-out">
              <SignInButton mode="modal">
                <button
                  type="button"
                  className="rounded bg-primary px-3 py-1.5 text-primary-foreground"
                >
                  {t("common.signIn")}
                </button>
              </SignInButton>
            </Show>
            <Show when="signed-in">
              <UserButton />
            </Show>
          </nav>
        </div>
      </header>
      <Outlet />
    </div>
  );
}
