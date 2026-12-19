import { describe, expect, test } from "vitest";
import type { UnifiedTitle } from "@/types/streaming";
import {
  applyLibraryProviderFilter,
  filterTitlesByUserProviders,
} from "@/lib/streaming/providers";

function title(partial: Partial<UnifiedTitle> & { id: string }): UnifiedTitle {
  return {
    name: partial.name ?? `Title ${partial.id}`,
    type: "movie",
    ...partial,
  };
}

describe("filterTitlesByUserProviders (discovery)", () => {
  test("drops titles with no matching subscription source", () => {
    const titles = [
      title({
        id: "1",
        sources: [{ providerId: "x", providerName: "Netflix", type: "sub" }],
      }),
      title({
        id: "2",
        sources: [
          { providerId: "y", providerName: "Crunchyroll", type: "sub" },
        ],
      }),
    ];
    const visible = filterTitlesByUserProviders(titles, ["netflix"]);
    expect(visible.map((t) => t.id)).toEqual(["1"]);
  });
});

describe("applyLibraryProviderFilter (membership)", () => {
  test("never drops a saved title after enrich when platforms do not match", () => {
    const titles = [
      title({
        id: "1393701",
        name: "Seed Movie",
        poster: "https://cdn.example.com/p.jpg",
        sources: [
          {
            providerId: "99",
            providerName: "Some Other Service",
            type: "sub",
          },
        ],
      }),
    ];
    const visible = applyLibraryProviderFilter(titles, [
      "netflix",
      "disney_plus",
    ]);
    expect(visible).toHaveLength(1);
    expect(visible[0].id).toBe("1393701");
    expect(visible[0].poster).toBe("https://cdn.example.com/p.jpg");
  });

  test("trims sources to matching platforms when available", () => {
    const titles = [
      title({
        id: "1",
        sources: [
          { providerId: "a", providerName: "Netflix", type: "sub" },
          { providerId: "b", providerName: "Crunchyroll", type: "sub" },
        ],
      }),
    ];
    const visible = applyLibraryProviderFilter(titles, ["netflix"]);
    expect(visible).toHaveLength(1);
    expect(visible[0].sources).toEqual([
      { providerId: "a", providerName: "Netflix", type: "sub" },
    ]);
  });

  test("keeps stubs with undefined sources", () => {
    const titles = [title({ id: "1", sources: undefined })];
    const visible = applyLibraryProviderFilter(titles, ["netflix"]);
    expect(visible).toHaveLength(1);
    expect(visible[0].sources).toBeUndefined();
  });
});
