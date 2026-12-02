import type { ReactNode } from "react";
import { useEffect, useState } from "react";
import {
  QueryClient,
  QueryClientProvider,
  useQueryClient,
} from "@tanstack/react-query";
import { NuqsAdapter } from "nuqs/adapters/react-router/v7";
import { Toaster } from "sonner";
import { useAuth } from "@clerk/react";
import { ThemeProvider } from "@/components/theme-provider";
import { TvModeProvider } from "@/components/tv-mode-context";
import { createQueryClient } from "@/lib/query";
import {
  installAuthFetchPatch,
  registerAuthTokenGetter,
} from "@/lib/auth-fetch";
import { createContext, useContext } from "react";

let browserQueryClient: QueryClient | undefined;

function getQueryClient() {
  browserQueryClient ??= createQueryClient();
  return browserQueryClient;
}

const AuthScopeContext = createContext<string | null | undefined>(undefined);

export function useAuthScope(): string | null | undefined {
  return useContext(AuthScopeContext);
}

function AuthQueryBoundary({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const { isLoaded, userId, getToken } = useAuth();
  const [scope, setScope] = useState<string | null | undefined>(undefined);

  useEffect(() => {
    installAuthFetchPatch();
    registerAuthTokenGetter(async () => getToken());
  }, [getToken]);

  useEffect(() => {
    if (!isLoaded) return;
    setScope((prev) => {
      if (prev !== undefined && prev !== (userId ?? null)) {
        queryClient.clear();
      }
      return userId ?? null;
    });
  }, [isLoaded, userId, queryClient]);

  return (
    <AuthScopeContext.Provider value={scope}>
      {children}
    </AuthScopeContext.Provider>
  );
}

export function AppProviders({ children }: { children: ReactNode }) {
  const queryClient = getQueryClient();

  return (
    <ThemeProvider attribute="class" defaultTheme="dark" enableSystem={false}>
      <QueryClientProvider client={queryClient}>
        <NuqsAdapter>
          <TvModeProvider isTv={false} uiMode="react">
            <AuthQueryBoundary>
              {children}
              <Toaster theme="dark" richColors closeButton />
            </AuthQueryBoundary>
          </TvModeProvider>
        </NuqsAdapter>
      </QueryClientProvider>
    </ThemeProvider>
  );
}
