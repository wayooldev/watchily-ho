import type { UnifiedTitle } from "@/types/streaming";

/** True when library/tile can show real content (not a stub skeleton). */
export function isLibraryTitleHydrated(title: UnifiedTitle): boolean {
  return Boolean(title.name?.trim() || title.poster?.startsWith("http"));
}
