import { setupClerkTestingToken } from "@clerk/testing/playwright";
import { expect, test } from "@playwright/test";
import {
  SEED_LIST_NAME,
  bearerHeaders,
  ensureSeedLibrary,
  refreshBearerToken,
} from "./helpers/auth";

test.describe("Clerk session (authenticated)", () => {
  test("profile + lists API return the signed-in test user data", async ({
    page,
    request,
  }) => {
    const token = await refreshBearerToken(page);
    const headers = bearerHeaders(token);
    await ensureSeedLibrary(request, headers);

    const profileRes = await request.get("/api/profile", { headers });
    expect(profileRes.status()).toBe(200);
    const profile = await profileRes.json();
    expect(profile.email).toBe(process.env.E2E_CLERK_USER_EMAIL);
    // E2E_CLERK_USER_ID is optional in CI secrets; assert shape when present.
    expect(typeof profile.id).toBe("string");
    expect(String(profile.id)).toMatch(/^user_/);
    if (process.env.E2E_CLERK_USER_ID) {
      expect(profile.id).toBe(process.env.E2E_CLERK_USER_ID);
    }
    expect(String(profile.display_name || "")).toMatch(/e2e/i);

    const listsRes = await request.get("/api/lists", { headers });
    expect(listsRes.status()).toBe(200);
    const lists = (await listsRes.json()).lists as Array<{
      id: string;
      name: string;
      item_count: number;
    }>;
    const seed = lists.find((l) => l.name === SEED_LIST_NAME);
    expect(seed, "expected seeded library list for E2E user").toBeTruthy();
    expect(seed!.item_count).toBeGreaterThanOrEqual(1);
  });

  test("likes API accepts the signed-in Clerk session", async ({
    page,
    request,
  }) => {
    const token = await refreshBearerToken(page);
    const res = await request.get("/api/likes", {
      headers: bearerHeaders(token),
    });
    expect(res.status()).toBe(200);
    const body = await res.json();
    if (Array.isArray(body.likedIds)) {
      expect(body.likedIds.length).toBeGreaterThanOrEqual(0);
    } else {
      expect(Array.isArray(body.likes)).toBe(true);
    }
  });

  test("library UI shows signed-in user lists", async ({ page, request }) => {
    const token = await refreshBearerToken(page);
    await ensureSeedLibrary(request, bearerHeaders(token));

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
    page,
    request,
  }) => {
    const token = await refreshBearerToken(page);
    const headers = bearerHeaders(token);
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
