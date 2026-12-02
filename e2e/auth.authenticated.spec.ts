import { expect, test } from "@playwright/test";
import fs from "node:fs";
import path from "node:path";

const tokenFile = path.join(process.cwd(), "playwright/.clerk/bearer.txt");

function bearerHeaders(): Record<string, string> {
  const token = fs.readFileSync(tokenFile, "utf8").trim();
  return { Authorization: `Bearer ${token}` };
}

test.describe("Clerk session (authenticated)", () => {
  test("likes API accepts the signed-in Clerk session", async ({ request }) => {
    const res = await request.get("/api/likes", { headers: bearerHeaders() });
    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(body).toHaveProperty("likes");
    expect(Array.isArray(body.likes)).toBe(true);
  });

  test("library loads for signed-in user", async ({ page }) => {
    await page.goto("/library");
    await expect(
      page.getByRole("heading", { name: /my library|mi biblioteca/i }),
    ).toBeVisible({ timeout: 30_000 });
    await expect(
      page.getByRole("button", { name: /sign in|iniciar sesión/i }),
    ).toHaveCount(0);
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

    const listed = await request.get("/api/likes", { headers });
    expect(listed.status()).toBe(200);
    const body = await listed.json();
    expect(
      (body.likes as Array<{ title_id: string }>).some(
        (l) => l.title_id === titleId,
      ),
    ).toBe(true);

    const del = await request.delete(
      `/api/likes?title_id=${encodeURIComponent(titleId)}`,
      { headers },
    );
    expect(del.status()).toBe(200);
  });
});
