import { setupClerkTestingToken } from "@clerk/testing/playwright";
import { expect, test } from "@playwright/test";

test.describe.configure({ mode: "serial" });

test.describe("Clerk login (signed out)", () => {
  test("sign-in page renders Clerk identifier field", async ({ page }) => {
    await setupClerkTestingToken({ page });
    await page.goto("/sign-in", { waitUntil: "domcontentloaded" });
    await expect(page.getByRole("textbox").first()).toBeVisible({
      timeout: 45_000,
    });
  });

  test("sign-up page renders Clerk identifier field", async ({ page }) => {
    await setupClerkTestingToken({ page });
    await page.goto("/sign-up", { waitUntil: "domcontentloaded" });
    await expect(page.getByRole("textbox").first()).toBeVisible({
      timeout: 45_000,
    });
  });

  test("protected likes API returns 401 when signed out", async ({
    request,
  }) => {
    const res = await request.get("/api/likes");
    expect(res.status()).toBe(401);
    await expect(res.json()).resolves.toMatchObject({ error: "Unauthorized" });
  });
});
