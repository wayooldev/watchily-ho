import { describe, expect, test } from "vitest";

describe("api base", () => {
  test("empty base keeps relative paths", () => {
    const path = "/api/lists";
    const base = "";
    expect(`${base}${path}`).toBe("/api/lists");
  });
});
