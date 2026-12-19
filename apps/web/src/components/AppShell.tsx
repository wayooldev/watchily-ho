import { Outlet } from "react-router-dom";
import { useAuth, useUser, SignInButton, UserButton } from "@clerk/react";
import { useTranslation } from "react-i18next";
import { HeaderClient } from "@/components/header-client";
import { FooterClient } from "@/components/footer-client";
import { PageTransition } from "@/components/page-transition";
import { ServiceWorkerRegister } from "@/components/pwa/service-worker-register";
import { InstallPrompt } from "@/components/pwa/install-prompt";

export function AppShell() {
  const { t } = useTranslation();
  const { isLoaded, isSignedIn } = useAuth();
  const { user } = useUser();

  const headerUser =
    isLoaded && isSignedIn && user
      ? ({
          id: user.id,
          email: user.primaryEmailAddress?.emailAddress ?? null,
        } as { id: string; email: string | null })
      : null;

  return (
    <div className="dark flex min-h-screen flex-col bg-background text-foreground">
      <ServiceWorkerRegister />
      <HeaderClient
        user={headerUser}
        signInSlot={
          !isLoaded ? null : isSignedIn ? (
            <UserButton />
          ) : (
            <SignInButton
              mode="modal"
              forceRedirectUrl="/library"
              fallbackRedirectUrl="/library"
            >
              <button
                type="button"
                className="rounded-lg bg-primary px-3 py-1.5 text-sm text-primary-foreground"
              >
                {t("common.signIn")}
              </button>
            </SignInButton>
          )
        }
      />
      <div className="flex-1">
        <PageTransition>
          <Outlet />
        </PageTransition>
      </div>
      <FooterClient />
      <InstallPrompt />
    </div>
  );
}
