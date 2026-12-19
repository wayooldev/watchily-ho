import { test, expect } from "@playwright/test";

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
  await expect(page.getByRole("button", { name: /sign in/i }).first()).toBeVisible();
});

test("Spanish copy is available via locale toggle", async ({ page }) => {
  await page.goto("/");
  await page.getByRole("button", { name: /spanish|español/i }).click();
  await expect(
    page.getByRole("heading", {
      name: /encuentra dónde ver cada título/i,
    }),
  ).toBeVisible({ timeout: PAGE_TIMEOUT });
  await expect(
    page.getByRole("button", { name: /iniciar sesión/i }).first(),
  ).toBeVisible();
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

test("PWA manifest starts at My Library", async ({ request }) => {
  const res = await request.get("/manifest.webmanifest");
  expect(res.status()).toBe(200);
  const body = await res.json();
  expect(body.start_url).toBe("/library");
  expect(JSON.stringify(body.shortcuts ?? [])).not.toMatch(/\/popular/);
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
