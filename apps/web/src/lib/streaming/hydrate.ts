import type { UnifiedTitle } from "@/types/streaming";

/** Normalize protocol-relative and bare URLs into an absolute http(s) poster URL. */
export function usablePosterUrl(
  poster: string | null | undefined,
): string | undefined {
  const raw = poster?.trim();
  if (!raw) return undefined;
  if (raw.startsWith("//")) return `https:${raw}`;
  if (raw.startsWith("http://") || raw.startsWith("https://")) return raw;
  return undefined;
}

/** True when library/tile can leave the stub skeleton (name and/or poster). */
export function isLibraryTitleHydrated(title: UnifiedTitle): boolean {
  return Boolean(title.name?.trim() || usablePosterUrl(title.poster));
}

/**
 * True when enrich should still run: missing poster and/or sources not loaded.
 * Name-only cache hits must still enrich so posters paint.
 */
export function needsLibraryEnrich(title: UnifiedTitle): boolean {
  if (!usablePosterUrl(title.poster)) return true;
  if (title.sources === undefined) return true;
  return false;
}
