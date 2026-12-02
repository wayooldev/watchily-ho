import { Navigate } from "react-router-dom";
import { Show, SignInButton } from "@clerk/react";
import { useTranslation } from "react-i18next";

export function HomePage() {
  const { t } = useTranslation();
  return (
    <>
      <Show when="signed-in">
        <Navigate to="/library" replace />
      </Show>
      <Show when="signed-out">
        <main className="container mx-auto max-w-6xl px-4 py-14 sm:px-6 sm:py-20">
          <div className="grid gap-10 md:grid-cols-2 md:items-center">
            <div>
              <h1 className="text-3xl font-bold tracking-tight sm:text-4xl md:text-5xl">
                {t("home.title", {
                  defaultValue: "Your streaming library, organized.",
                })}
              </h1>
              <p className="mt-4 text-base text-muted-foreground sm:text-lg">
                {t("home.description", {
                  defaultValue:
                    "Track what you watch across Netflix, Disney+, and more.",
                })}
              </p>
            </div>
            <div className="flex justify-center md:justify-end">
              <SignInButton mode="modal">
                <button
                  type="button"
                  className="rounded-lg bg-primary px-6 py-3 font-medium text-primary-foreground"
                >
                  {t("common.signIn")}
                </button>
              </SignInButton>
            </div>
          </div>
        </main>
      </Show>
    </>
  );
}
