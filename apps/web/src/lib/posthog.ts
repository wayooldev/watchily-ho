import posthog from "posthog-js";

export const ANALYTICS_APP = "wat" as const;

let initialized = false;

export function initPostHog(): void {
  if (initialized || typeof window === "undefined") return;
  const key = (import.meta.env.VITE_POSTHOG_KEY as string | undefined)?.trim();
  if (!key) return;
  const host =
    (import.meta.env.VITE_POSTHOG_HOST as string | undefined)?.trim() ||
    "https://us.i.posthog.com";

  posthog.init(key, {
    api_host: host,
    autocapture: false,
    disable_session_recording: true,
    capture_pageview: true,
    capture_pageleave: true,
  });
  posthog.register({ app: ANALYTICS_APP });
  initialized = true;
}

export function captureEvent(
  event: string,
  properties?: Record<string, unknown>,
): void {
  if (!initialized) return;
  posthog.capture(event, { app: ANALYTICS_APP, ...properties });
}
