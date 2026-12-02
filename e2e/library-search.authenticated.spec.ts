import { setupClerkTestingToken } from "@clerk/testing/playwright";
import { expect, test } from "@playwright/test";
import fs from "node:fs";
import path from "node:path";

const tokenFile = path.join(process.cwd(), "playwright/.clerk/bearer.txt");
const SEED_LIST_NAME = "E2E Seed List";

function bearerHeaders(): Record<string, string> {
  const token = fs.readFileSync(tokenFile, "utf8").trim();
  return { Authorization: `Bearer ${token}` };
}

test.describe("Library + Search (authenticated)", () => {
  test("search API returns titles for a known query", async ({ request }) => {
    const res = await request.get("/api/titles/search?q=spiderman&country=MX", {
      headers: bearerHeaders(),
    });
    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(Array.isArray(body.titles)).toBe(true);
    expect(body.titles.length).toBeGreaterThan(0);
    expect(String(body.titles[0].name || "")).toMatch(/spider/i);
  });

  test("search UI interpolates the query and shows results", async ({
    page,
  }) => {
    await setupClerkTestingToken({ page });
    await page.goto("/search?q=spiderman", { waitUntil: "domcontentloaded" });

    await expect(page.getByRole("search")).toBeVisible({ timeout: 30_000 });
    await expect(page.getByRole("textbox").first()).toHaveValue(/spiderman/i);

    const heading = page.getByRole("heading", { level: 1 });
    await expect(heading).toBeVisible({ timeout: 30_000 });
    await expect(heading).toContainText(/spiderman/i);
    await expect(heading).not.toContainText("{query}");

    // Results grid (not the empty-state copy)
    await expect(
      page.getByText(/no results for this search|no hay resultados/i),
    ).toHaveCount(0, { timeout: 30_000 });
    await expect(page.locator('a[href^="/title/"]').first()).toBeVisible({
      timeout: 30_000,
    });
  });

  test("library updating spinner clears after enrich", async ({ page }) => {
    await setupClerkTestingToken({ page });
    await page.goto("/library", { waitUntil: "domcontentloaded" });

    await expect(
      page.getByRole("heading", { name: /my library|mi biblioteca/i }),
    ).toBeVisible({ timeout: 30_000 });
    await expect(page.getByText(SEED_LIST_NAME)).toBeVisible({
      timeout: 30_000,
    });

    const updating = page.getByText(/updating|actualizando/i);
    // May appear briefly while enriching; must eventually go away.
    await expect(updating).toHaveCount(0, { timeout: 60_000 });
  });

  test("library enrich API hydrates a seed title from cache or provider", async ({
    request,
  }) => {
    const headers = bearerHeaders();
    const listsRes = await request.get("/api/lists", { headers });
    expect(listsRes.status()).toBe(200);
    const lists = (await listsRes.json()).lists as Array<{
      id: string;
      name: string;
    }>;
    const seed = lists.find((l) => l.name === SEED_LIST_NAME);
    expect(seed).toBeTruthy();

    const itemsRes = await request.get(`/api/lists/${seed!.id}/items`, {
      headers,
    });
    expect(itemsRes.status()).toBe(200);
    const items = (await itemsRes.json()).items as Array<{ title_id: string }>;
    expect(items.length).toBeGreaterThan(0);

    const enrich = await request.post("/api/library/titles/enrich", {
      headers,
      data: {
        ids: items.slice(0, 3).map((it) => String(it.title_id)),
        country: "MX",
      },
    });
    expect(enrich.status()).toBe(200);
    const body = await enrich.json();
    expect(Array.isArray(body.titles)).toBe(true);
    expect(body.titles.length).toBeGreaterThan(0);
    const hydrated = body.titles[0];
    expect(String(hydrated.id || "")).not.toBe("");
    expect(
      Boolean(String(hydrated.name || "").trim()) ||
        String(hydrated.poster || "").startsWith("http"),
    ).toBe(true);
  });
});
