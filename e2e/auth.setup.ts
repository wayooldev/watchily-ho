import { clerk, setupClerkTestingToken } from "@clerk/testing/playwright";
import { expect, test as setup } from "@playwright/test";
import fs from "node:fs";
import path from "node:path";

const authDir = path.join(process.cwd(), "playwright/.clerk");
const authFile = path.join(authDir, "user.json");
const tokenFile = path.join(authDir, "bearer.txt");

setup.describe.configure({ mode: "serial" });
setup.setTimeout(120_000);

/**
 * Vite SPA talks to Go with Authorization: Bearer (Clerk session JWT).
 * Cookies alone are enough for the Clerk React UI, but API checks need the token.
 */
setup("authenticate and save storage state", async ({ page }) => {
  const email = process.env.E2E_CLERK_USER_EMAIL;
  setup.skip(
    !email || !process.env.CLERK_SECRET_KEY,
    "Set E2E_CLERK_USER_EMAIL + CLERK_SECRET_KEY (see .env.test.example)",
  );

  await setupClerkTestingToken({ page });
  await page.goto("/sign-in", { waitUntil: "domcontentloaded" });
  await clerk.loaded({ page });
  await page.waitForFunction(() => Boolean(window.Clerk?.client), null, {
    timeout: 30_000,
  });

  await clerk.signIn({
    page,
    emailAddress: email!,
  });

  await page.goto("/library", { waitUntil: "domcontentloaded" });
  await page.waitForFunction(
    () => Boolean(window.Clerk?.session),
    null,
    { timeout: 30_000 },
  );

  const token = await page.evaluate(async () => {
    return window.Clerk?.session?.getToken() ?? null;
  });
  expect(token, "expected Clerk session JWT").toBeTruthy();

  fs.mkdirSync(authDir, { recursive: true });
  fs.writeFileSync(tokenFile, token!, "utf8");

  const likes = await page.request.get("/api/likes", {
    headers: { Authorization: `Bearer ${token}` },
  });
  expect(likes.status(), "expected signed-in /api/likes").toBe(200);

  // Seed platforms so library/search UI is not blocked by empty provider filter.
  const providers = await page.request.put("/api/profile/providers", {
    headers: { Authorization: `Bearer ${token}` },
    data: {
      providerIds: ["netflix", "disney_plus", "amazon_prime", "hbo_max"],
    },
  });
  expect(providers.status(), "expected seed providers").toBe(200);

  await page.context().storageState({ path: authFile });
});

