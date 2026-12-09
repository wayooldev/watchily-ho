import * as Sentry from "@sentry/react";

import { scrubSentryEvent } from "@/lib/observability/sentry-scrub";

const dsn = (import.meta.env.VITE_SENTRY_DSN || "").trim();

const environment = (
  import.meta.env.VITE_SENTRY_ENVIRONMENT ||
  import.meta.env.MODE ||
  "development"
).trim();

const release = (
  import.meta.env.VITE_SENTRY_RELEASE ||
  import.meta.env.VITE_VERCEL_GIT_COMMIT_SHA ||
  undefined
)?.trim();

/** No-op when DSN is absent — app must keep working offline / local. */
export function initSentry(): void {
  if (!dsn || dsn.includes("placeholder")) {
    return;
  }

  const apiBase = (
    import.meta.env.VITE_API_BASE_URL || "http://127.0.0.1:8080"
  ).replace(/\/$/, "");

  Sentry.init({
    dsn,
    environment,
    release,
    sendDefaultPii: false,
    integrations: [
      Sentry.browserTracingIntegration({
        enableInp: true,
      }),
    ],
    tracesSampleRate: environment === "production" ? 0.15 : 0.5,
    tracePropagationTargets: [
      "localhost",
      "127.0.0.1",
      apiBase,
      /^\//,
      /^https:\/\/([^/]*\.)?wayool\.com/i,
    ],
    beforeSend(event) {
      const scrubbed = scrubSentryEvent(
        event as unknown as Record<string, unknown>,
      );
      return scrubbed as unknown as typeof event | null;
    },
    beforeBreadcrumb(breadcrumb) {
      if (breadcrumb.data) {
        const data = { ...breadcrumb.data } as Record<string, unknown>;
        delete data.from;
        if (typeof data.url === "string") {
          data.url = data.url.split("?")[0];
        }
        breadcrumb.data = data;
      }
      if (
        breadcrumb.category === "ui.input" ||
        breadcrumb.category === "ui.click"
      ) {
        return null;
      }
      return breadcrumb;
    },
  });
}
