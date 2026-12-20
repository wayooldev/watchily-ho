import { setupClerkTestingToken } from "@clerk/testing/playwright";
import { expect, test } from "@playwright/test";
import {
  SEED_LIST_NAME,
  SEED_TITLE_ID,
  bearerHeaders,
  ensureSeedLibrary,
  refreshBearerToken,
} from "./helpers/auth";

const API_BASE =
  process.env.E2E_API_BASE_URL || "https://api.watchily.wayool.com";

test.describe("Library + Search (authenticated)", () => {
  test("search API returns titles for a known query", async ({
    page,
    request,
  }) => {
    const token = await refreshBearerToken(page);
    const res = await request.get(
      `${API_BASE}/api/titles/search?q=spiderman&country=MX`,
      { headers: bearerHeaders(token) },
    );

    if (res.status() === 502 || res.status() === 429) {
      test.info().annotations.push({
        type: "note",
        description:
          "Watchmode upstream unavailable/quota — UI interpolation covered separately",
      });
      test.skip(true, `search upstream status ${res.status()}`);
      return;
    }

    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(Array.isArray(body.titles)).toBe(true);
    expect(body.titles.length).toBeGreaterThan(0);
    expect(String(body.titles[0].name || "")).toMatch(/spider/i);
  });

  test("search UI interpolates the query (never shows {query})", async ({
    page,
    request,
  }) => {
    const token = await refreshBearerToken(page);
    await ensureSeedLibrary(request, bearerHeaders(token));

    await setupClerkTestingToken({ page });
    await page.goto("/search?q=spiderman", { waitUntil: "domcontentloaded" });

    await expect(page.getByRole("search")).toBeVisible({ timeout: 30_000 });
    const searchbox = page.getByRole("searchbox");
    await expect(searchbox).toBeVisible({ timeout: 30_000 });
    await expect(searchbox).toHaveValue(/spiderman/i);

    const heading = page.getByRole("heading", { level: 1 });
    await expect(heading).toBeVisible({ timeout: 30_000 });
    await expect(heading).not.toHaveText(/searching|buscando/i, {
      timeout: 45_000,
    });
    // Core regression: next-intl-style `{query}` must be substituted.
    await expect(heading).toContainText(/spiderman/i, { timeout: 15_000 });
    await expect(heading).not.toContainText("{query}");

    const resultLink = page.locator('a[href^="/title/"]').first();
    const empty = page.getByText(
      /no results for this search|no hay resultados/i,
    );
    const error = page.getByText(
      /search failed|error|algo salió mal|try again/i,
    );

    // Prefer results when Watchmode is healthy; otherwise accept settled error.
    if (await resultLink.isVisible().catch(() => false)) {
      await expect(empty).toHaveCount(0);
      return;
    }
    await expect(error.or(empty)).toBeVisible({ timeout: 5_000 });
  });

  test("library updating spinner clears after enrich", async ({
    page,
    request,
  }) => {
    const token = await refreshBearerToken(page);
    await ensureSeedLibrary(request, bearerHeaders(token));

    await setupClerkTestingToken({ page });
    await page.goto("/library", { waitUntil: "domcontentloaded" });

    await expect(
      page.getByRole("heading", { name: /my library|mi biblioteca/i }),
    ).toBeVisible({ timeout: 30_000 });
    await expect(page.getByText(SEED_LIST_NAME)).toBeVisible({
      timeout: 30_000,
    });

    const updating = page.getByText(/updating|actualizando/i);
    await expect(updating).toHaveCount(0, { timeout: 60_000 });
  });

  test("library enrich API hydrates a seed title from cache or provider", async ({
    page,
    request,
  }) => {
    const token = await refreshBearerToken(page);
    const headers = bearerHeaders(token);
    await ensureSeedLibrary(request, headers);

    const listsRes = await request.get(`${API_BASE}/api/lists`, { headers });
    expect(listsRes.status()).toBe(200);
    const lists = (await listsRes.json()).lists as Array<{
      id: string;
      name: string;
    }>;
    const seed = lists.find((l) => l.name === SEED_LIST_NAME);
    expect(seed).toBeTruthy();

    const itemsRes = await request.get(
      `${API_BASE}/api/lists/${seed!.id}/items`,
      { headers },
    );
    expect(itemsRes.status()).toBe(200);
    const items = (await itemsRes.json()).items as Array<{ title_id: string }>;
    expect(items.length).toBeGreaterThan(0);

    const ids = items
      .slice(0, 3)
      .map((it) => String(it.title_id || "").trim())
      .filter(Boolean);
    expect(ids.length).toBeGreaterThan(0);

    const enrich = await request.post(
      `${API_BASE}/api/library/titles/enrich`,
      {
        headers,
        data: { ids, country: "MX" },
      },
    );
    const enrichText = await enrich.text();
    expect(enrich.status(), `enrich body=${enrichText}`).toBe(200);
    const body = JSON.parse(enrichText) as {
      titles: Array<{ id?: string; name?: string; poster?: string }>;
    };
    expect(Array.isArray(body.titles)).toBe(true);
    expect(body.titles.length).toBeGreaterThan(0);
    const hydrated = body.titles[0];
    expect(String(hydrated.id || "")).not.toBe("");
    expect(
      Boolean(String(hydrated.name || "").trim()) ||
        String(hydrated.poster || "").startsWith("http"),
    ).toBe(true);
  });

  test("popular URL redirects to search for signed-in users", async ({
    page,
  }) => {
    await setupClerkTestingToken({ page });
    await page.goto("/popular", { waitUntil: "domcontentloaded" });
    await expect(page).toHaveURL(/\/search\/?$/, { timeout: 30_000 });
    await expect(page.getByRole("search")).toBeVisible({ timeout: 30_000 });
  });

  test("library boot returns poster for enriched seed title", async ({
    page,
    request,
  }) => {
    const token = await refreshBearerToken(page);
    const headers = bearerHeaders(token);
    await ensureSeedLibrary(request, headers);

    await request.post(`${API_BASE}/api/library/titles/enrich`, {
      headers,
      data: { ids: [SEED_TITLE_ID], country: "MX" },
    });

    const boot = await request.get(`${API_BASE}/api/library/boot`, {
      headers,
    });
    expect(boot.status()).toBe(200);
    const body = (await boot.json()) as {
      titles?: Record<string, { poster?: string; name?: string }>;
    };
    const seeded = body.titles?.[SEED_TITLE_ID];
    expect(seeded, "boot titles should include seed id").toBeTruthy();
    const poster = String(seeded?.poster || "");
    expect(
      /^https?:\/\//.test(poster) || poster.startsWith("//"),
      `expected boot poster for ${SEED_TITLE_ID}, got ${poster || "(empty)"}`,
    ).toBe(true);
  });

  test("library keeps seed tile visible after enrich", async ({
    page,
    request,
  }) => {
    test.setTimeout(120_000);
    const token = await refreshBearerToken(page);
    const headers = bearerHeaders(token);
    await ensureSeedLibrary(request, headers);

    await request.post(`${API_BASE}/api/library/titles/enrich`, {
      headers,
      data: { ids: [SEED_TITLE_ID], country: "MX" },
    });

    await setupClerkTestingToken({ page });
    await page.goto("/library", { waitUntil: "domcontentloaded" });
    await expect(
      page.getByRole("heading", { name: /my library|mi biblioteca/i }),
    ).toBeVisible({ timeout: 30_000 });
    await expect(page.getByText(SEED_LIST_NAME)).toBeVisible({
      timeout: 30_000,
    });

    const tile = page.locator(`a[href="/title/${SEED_TITLE_ID}"]`).first();
    await expect(tile).toBeVisible({ timeout: 60_000 });
    const poster = tile.locator("img").first();
    await expect(poster).toBeVisible({ timeout: 60_000 });
    await expect
      .poll(
        async () =>
          poster.evaluate((img) => (img as HTMLImageElement).naturalWidth),
        { timeout: 30_000 },
      )
      .toBeGreaterThan(0);
  });

  test("title detail paints poster after enrich", async ({ page, request }) => {
    test.setTimeout(120_000);
    const token = await refreshBearerToken(page);
    const headers = bearerHeaders(token);
    await ensureSeedLibrary(request, headers);

    const enrich = await request.post(`${API_BASE}/api/library/titles/enrich`, {
      headers,
      data: { ids: [SEED_TITLE_ID], country: "MX" },
    });
    expect(enrich.status()).toBe(200);
    const enrichBody = (await enrich.json()) as {
      titles: Array<{ poster?: string; name?: string }>;
    };
    const posterUrl = String(enrichBody.titles?.[0]?.poster || "");
    test.skip(
      !/^https?:\/\//.test(posterUrl) && !posterUrl.startsWith("//"),
      "upstream enrich returned no poster URL for seed title",
    );

    await setupClerkTestingToken({ page });
    // Detail page is not provider-filtered (library tiles can hide after enrich
    // when sources do not match the active platform chips).
    await page.goto(`/title/${SEED_TITLE_ID}`, {
      waitUntil: "domcontentloaded",
    });

    const titleName = String(enrichBody.titles?.[0]?.name || "").trim();
    const poster = titleName
      ? page.getByRole("img", { name: titleName })
      : page.locator("main img[src^='http']").first();
    await expect(poster).toBeVisible({ timeout: 60_000 });
    const src = await poster.getAttribute("src");
    expect(src).toMatch(/^https?:\/\//);
    await expect
      .poll(
        async () =>
          poster.evaluate((img) => (img as HTMLImageElement).naturalWidth),
        { timeout: 30_000 },
      )
      .toBeGreaterThan(0);

    await page.screenshot({
      path: "qa-screenshots/e2e-title-poster.png",
      fullPage: true,
    });
  });
});
