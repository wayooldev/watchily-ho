import { Outlet } from "react-router-dom";
import { useAuth, useUser, UserButton } from "@clerk/react";
import { HeaderClient } from "@/components/header-client";
import { FooterClient } from "@/components/footer-client";
import { PageTransition } from "@/components/page-transition";
import { ServiceWorkerRegister } from "@/components/pwa/service-worker-register";
import { InstallPrompt } from "@/components/pwa/install-prompt";

export function AppShell() {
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
        signInSlot={!isLoaded || !isSignedIn ? null : <UserButton />}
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
