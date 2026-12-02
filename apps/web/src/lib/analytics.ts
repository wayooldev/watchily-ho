export const ANALYTICS_APP_TAG = "app:wat" as const;
export function captureProductEvent(
  _event: string,
  _props?: Record<string, unknown>,
) {}
export function initializePostHog() {
  return false;
}
export function isPostHogConfigured() {
  return false;
}
export function syncPostHogIdentity(_userId: string | null) {}
