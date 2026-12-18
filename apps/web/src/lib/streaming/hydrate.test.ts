import { describe, expect, test } from "vitest";
import type { UnifiedTitle } from "@/types/streaming";
import {
  isLibraryTitleHydrated,
  needsLibraryEnrich,
  usablePosterUrl,
} from "@/lib/streaming/hydrate";

function title(partial: Partial<UnifiedTitle>): UnifiedTitle {
  return {
    id: "1",
    name: "",
    type: "movie",
    ...partial,
  };
}

describe("usablePosterUrl", () => {
  test("accepts https posters", () => {
    expect(usablePosterUrl("https://cdn.example.com/p.jpg")).toBe(
      "https://cdn.example.com/p.jpg",
    );
  });

  test("accepts http posters", () => {
    expect(usablePosterUrl("http://cdn.example.com/p.jpg")).toBe(
      "http://cdn.example.com/p.jpg",
    );
  });

  test("normalizes protocol-relative URLs", () => {
    expect(usablePosterUrl("//cdn.example.com/p.jpg")).toBe(
      "https://cdn.example.com/p.jpg",
    );
  });

  test("rejects empty and relative paths", () => {
    expect(usablePosterUrl("")).toBeUndefined();
    expect(usablePosterUrl("   ")).toBeUndefined();
    expect(usablePosterUrl("/local/poster.jpg")).toBeUndefined();
    expect(usablePosterUrl(undefined)).toBeUndefined();
  });
});

describe("isLibraryTitleHydrated", () => {
  test("true with name only", () => {
    expect(isLibraryTitleHydrated(title({ name: "Spider-Man" }))).toBe(true);
  });

  test("true with poster only", () => {
    expect(
      isLibraryTitleHydrated(
        title({ poster: "https://cdn.example.com/p.jpg" }),
      ),
    ).toBe(true);
  });

  test("false for empty stub", () => {
    expect(isLibraryTitleHydrated(title({}))).toBe(false);
  });
});

describe("needsLibraryEnrich", () => {
  test("name-only still needs enrich for posters/sources", () => {
    expect(needsLibraryEnrich(title({ name: "Spider-Man" }))).toBe(true);
  });

  test("poster without sources still needs enrich", () => {
    expect(
      needsLibraryEnrich(
        title({
          name: "Spider-Man",
          poster: "https://cdn.example.com/p.jpg",
          sources: undefined,
        }),
      ),
    ).toBe(true);
  });

  test("poster + sources does not need enrich", () => {
    expect(
      needsLibraryEnrich(
        title({
          name: "Spider-Man",
          poster: "https://cdn.example.com/p.jpg",
          sources: [{ providerId: "8", providerName: "Netflix", type: "sub" }],
        }),
      ),
    ).toBe(false);
  });

  test("protocol-relative poster counts as usable", () => {
    expect(
      needsLibraryEnrich(
        title({
          poster: "//cdn.example.com/p.jpg",
          sources: [{ providerId: "8", providerName: "Netflix", type: "sub" }],
        }),
      ),
    ).toBe(false);
  });
});
