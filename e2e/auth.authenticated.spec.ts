import { setupClerkTestingToken } from "@clerk/testing/playwright";
import { expect, test } from "@playwright/test";
import fs from "node:fs";
import path from "node:path";

const tokenFile = path.join(process.cwd(), "playwright/.clerk/bearer.txt");
const SEED_LIST_NAME = "E2E Seed List";
const SEED_TITLE_ID = "1393701";

function bearerHeaders(): Record<string, string> {
  const token = fs.readFileSync(tokenFile, "utf8").trim();
  return { Authorization: `Bearer ${token}` };
}

test.describe("Clerk session (authenticated)", () => {
  test("profile + lists API return the signed-in test user data", async ({
    request,
  }) => {
    const headers = bearerHeaders();

    const profileRes = await request.get("/api/profile", { headers });
    expect(profileRes.status()).toBe(200);
    const profile = await profileRes.json();
    expect(profile).toMatchObject({
      id: process.env.E2E_CLERK_USER_ID,
      email: process.env.E2E_CLERK_USER_EMAIL,
    });
    expect(String(profile.display_name || "")).toMatch(/e2e/i);

    const listsRes = await request.get("/api/lists", { headers });
    expect(listsRes.status()).toBe(200);
    let lists = (await listsRes.json()).lists as Array<{
      id: string;
      name: string;
      item_count: number;
    }>;

    let seed = lists.find((l) => l.name === SEED_LIST_NAME);
    if (!seed) {
      const created = await request.post("/api/lists", {
        headers,
        data: { name: SEED_LIST_NAME },
      });
      expect(created.status()).toBe(200);
      seed = (await created.json()) as { id: string; name: string; item_count: number };
      const item = await request.post(`/api/lists/${seed.id}/items`, {
        headers,
        data: { title_id: SEED_TITLE_ID, title_type: "movie" },
      });
      expect(item.status()).toBe(200);
      lists = (await (await request.get("/api/lists", { headers })).json())
        .lists;
      seed = lists.find((l) => l.name === SEED_LIST_NAME);
    }

    expect(seed, "expected seeded library list for E2E user").toBeTruthy();
    expect(seed!.item_count).toBeGreaterThanOrEqual(1);
  });

  test("likes API accepts the signed-in Clerk session", async ({ request }) => {
    const res = await request.get("/api/likes", { headers: bearerHeaders() });
    expect(res.status()).toBe(200);
    const body = await res.json();
    // Prefer likedIds (Vite client contract); tolerate legacy { likes: [] }.
    if (Array.isArray(body.likedIds)) {
      expect(body.likedIds.length).toBeGreaterThanOrEqual(0);
    } else {
      expect(Array.isArray(body.likes)).toBe(true);
    }
  });

  test("library UI shows signed-in user lists", async ({ page }) => {
    await setupClerkTestingToken({ page });
    await page.goto("/library", { waitUntil: "domcontentloaded" });
    await expect(
      page.getByRole("heading", { name: /my library|mi biblioteca/i }),
    ).toBeVisible({ timeout: 30_000 });
    await expect(
      page.getByRole("button", { name: /sign in|iniciar sesión/i }),
    ).toHaveCount(0);
    await expect(page.getByText(SEED_LIST_NAME)).toBeVisible({
      timeout: 30_000,
    });
    await page.screenshot({
      path: "qa-screenshots/e2e-library-seed.png",
      fullPage: true,
    });
  });

  test("can like and unlike a title via API (mutation)", async ({
    request,
  }) => {
    const headers = bearerHeaders();
    const titleId = `e2e-movie-${Date.now()}`;
    const put = await request.put("/api/likes", {
      headers,
      data: { title_id: titleId, title_type: "movie" },
    });
    expect(put.status()).toBe(200);
    await expect(put.json()).resolves.toMatchObject({ ok: true });

    const listed = await request.get(
      `/api/likes?ids=${encodeURIComponent(titleId)}`,
      { headers },
    );
    expect(listed.status()).toBe(200);
    const body = await listed.json();
    const likedIds: string[] = Array.isArray(body.likedIds)
      ? body.likedIds.map(String)
      : Array.isArray(body.likes)
        ? body.likes.map((l: { title_id?: string }) => String(l.title_id))
        : [];
    expect(likedIds).toContain(titleId);

    const del = await request.delete(
      `/api/likes?title_id=${encodeURIComponent(titleId)}`,
      { headers },
    );
    expect(del.status()).toBe(200);
  });
});
