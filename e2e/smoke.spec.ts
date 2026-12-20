import { devices, expect, test } from "@playwright/test";

const PAGE_TIMEOUT = 30_000;

test("landing page loads for signed-out visitors", async ({ page }) => {
  await page.goto("/");
  await expect(
    page.getByRole("heading", {
      name: /find where to watch every title/i,
    }),
  ).toBeVisible();
  await expect(
    page.getByText(/sign in and pick your streaming services/i),
  ).toBeVisible();
  await expect(page.getByRole("textbox", { name: /email/i })).toBeVisible({
    timeout: PAGE_TIMEOUT,
  });
  await expect(
    page.getByRole("button", { name: /^(sign in|iniciar sesión)$/i }),
  ).toHaveCount(0);
  await expect(
    page.getByRole("button", { name: /^(english|spanish|inglés|español)$/i }),
  ).toHaveCount(0);
});

test("Spanish copy is available from stored locale", async ({ page }) => {
  await page.addInitScript(() => {
    localStorage.setItem("watchily.locale", "es");
  });
  await page.goto("/");
  await expect(
    page.getByRole("heading", {
      name: /encuentra dónde ver cada título/i,
    }),
  ).toBeVisible({ timeout: PAGE_TIMEOUT });
  await expect(page.getByRole("textbox", { name: /email/i })).toBeVisible({
    timeout: PAGE_TIMEOUT,
  });
  await expect(
    page.getByRole("button", { name: /^(sign in|iniciar sesión)$/i }),
  ).toHaveCount(0);
});

test("mobile web shows the PWA install banner", async ({ browser, baseURL }) => {
  const context = await browser.newContext({
    ...devices["Pixel 7"],
    baseURL,
  });
  const page = await context.newPage();
  await page.goto("/");
  await expect(
    page.getByRole("dialog", { name: /install watchily|instalar watchily/i }),
  ).toBeVisible({ timeout: PAGE_TIMEOUT });
  await context.close();
});

test("search page exposes a search form", async ({ page }) => {
  await page.goto("/search");
  await expect(page.getByRole("search")).toBeVisible({
    timeout: PAGE_TIMEOUT,
  });
  await expect(page.getByRole("searchbox").first()).toBeVisible({
    timeout: PAGE_TIMEOUT,
  });
});

test("legacy /popular redirects to /search", async ({ page }) => {
  await page.goto("/popular", { waitUntil: "domcontentloaded" });
  await expect(page).toHaveURL(/\/search\/?$/, { timeout: PAGE_TIMEOUT });
  await expect(page.getByRole("search")).toBeVisible({
    timeout: PAGE_TIMEOUT,
  });
});

test("PWA manifest starts at the landing", async ({ request }) => {
  const res = await request.get("/manifest.webmanifest");
  expect(res.status()).toBe(200);
  const body = await res.json();
  expect(body.start_url).toBe("/");
  expect(JSON.stringify(body.shortcuts ?? [])).not.toMatch(/\/popular/);
});

test("signed-out library opens the landing", async ({ page }) => {
  await page.goto("/library");
  await expect(page).toHaveURL(/\/?$/, { timeout: PAGE_TIMEOUT });
  await expect(
    page.getByRole("heading", {
      name: /find where to watch every title/i,
    }),
  ).toBeVisible({ timeout: PAGE_TIMEOUT });
  await expect(page.getByText(/^sign in$/i)).toHaveCount(0);
});

test("protected API returns 401 when signed out", async ({ request }) => {
  const res = await request.get("/api/lists");
  expect(res.status()).toBe(401);
});

test("TV entry shows pairing code UI", async ({ page }) => {
  await page.goto("/tv", {
    waitUntil: "domcontentloaded",
    timeout: PAGE_TIMEOUT,
  });
  await expect(page.getByRole("heading", { name: /watchily tv/i })).toBeVisible({
    timeout: PAGE_TIMEOUT,
  });
  await expect(page.getByText(/enter this code/i)).toBeVisible();
  await expect(page.getByText(/status:/i)).toBeVisible();
});
