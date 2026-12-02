import { describe, expect, test } from "bun:test";
import i18n from "./index";

describe("i18n next-intl-style interpolation", () => {
  test("search.resultsFor substitutes {query}", async () => {
    await i18n.changeLanguage("en");
    const text = i18n.t("search.resultsFor", { query: "spiderman" });
    expect(text).toContain("spiderman");
    expect(text).not.toContain("{query}");
  });

  test("Spanish search.resultsFor substitutes {query}", async () => {
    await i18n.changeLanguage("es");
    const text = i18n.t("search.resultsFor", { query: "spiderman" });
    expect(text).toContain("spiderman");
    expect(text).not.toContain("{query}");
  });
});
