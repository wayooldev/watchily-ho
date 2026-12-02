import { describe, expect, test } from "bun:test";

type MiniTitle = { id: string; sources?: Array<{ type: string }> };

function visibleSearchTitles(
  titles: MiniTitle[],
  matchesProvider: (title: MiniTitle) => boolean,
): MiniTitle[] {
  return titles.filter((title) => {
    if (!title.sources?.length) return true;
    return matchesProvider(title);
  });
}

describe("search visibility with provider filter", () => {
  test("keeps titles that have no sources yet (autocomplete)", () => {
    const titles: MiniTitle[] = [
      { id: "1", sources: [{ type: "sub" }] },
      { id: "2", sources: [] },
      { id: "3" },
    ];
    const visible = visibleSearchTitles(titles, () => false);
    expect(visible.map((t) => t.id)).toEqual(["2", "3"]);
  });

  test("still filters titles that already have sources", () => {
    const titles: MiniTitle[] = [
      { id: "1", sources: [{ type: "sub" }] },
      { id: "2", sources: [{ type: "sub" }] },
    ];
    const visible = visibleSearchTitles(titles, (t) => t.id === "1");
    expect(visible.map((t) => t.id)).toEqual(["1"]);
  });
});
