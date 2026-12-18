import { Navigate } from "react-router-dom";
import { SignIn, useAuth } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { AnimatedSection } from "@/components/animated-section";

export function HomePage() {
  const { t } = useTranslation();
  const { isLoaded, isSignedIn } = useAuth();

  if (!isLoaded) {
    return (
      <main className="container mx-auto max-w-6xl px-4 py-14 sm:px-6 sm:py-20">
        <p className="text-muted-foreground">{t("common.loading")}</p>
      </main>
    );
  }

  if (isSignedIn) {
    return <Navigate to="/library" replace />;
  }

  return (
    <main className="container mx-auto max-w-6xl px-4 sm:px-6">
      <AnimatedSection>
        <section className="relative py-14 sm:py-20">
          <div className="grid gap-10 md:grid-cols-2 md:items-center">
            <div className="text-left">
              <h1 className="text-3xl font-bold tracking-tight text-foreground sm:text-4xl md:text-5xl">
                {t("home.title")}
              </h1>
              <p className="mt-4 text-base text-muted-foreground sm:text-lg">
                {t("home.description")}
              </p>
            </div>
            <div className="flex justify-center md:justify-end">
              <div className="w-full max-w-md overflow-hidden rounded-xl border border-white/10 bg-card/50 p-1 shadow-sm">
                <SignIn
                  routing="hash"
                  signUpUrl="/sign-up"
                  forceRedirectUrl="/library"
                  fallbackRedirectUrl="/library"
                />
              </div>
            </div>
          </div>
        </section>
      </AnimatedSection>
    </main>
  );
}
