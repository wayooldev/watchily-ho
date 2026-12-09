import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { ClerkProvider } from "@clerk/react";
import { dark } from "@clerk/themes";
import "./i18n";
import "./index.css";
import App from "./App";
import { installAuthFetchPatch } from "@/lib/auth-fetch";
import { initPostHog } from "@/lib/posthog";
import { initSentry } from "@/instrument";

initSentry();
initPostHog();
installAuthFetchPatch();

const publishableKey = (
  import.meta.env.VITE_CLERK_PUBLISHABLE_KEY as string | undefined
)?.trim();

if (!publishableKey || !publishableKey.startsWith("pk_")) {
  const root = document.getElementById("root");
  if (root) {
    root.innerHTML = `<pre style="padding:2rem;color:#f88;font:14px/1.4 ui-monospace,monospace">Missing VITE_CLERK_PUBLISHABLE_KEY in apps/web/.env.local (UTF-8 without BOM).</pre>`;
  }
  throw new Error("Missing VITE_CLERK_PUBLISHABLE_KEY");
}

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <ClerkProvider
      publishableKey={publishableKey}
      afterSignOutUrl="/"
      appearance={{ baseTheme: dark } as never}
    >
      <App />
    </ClerkProvider>
  </StrictMode>,
);
