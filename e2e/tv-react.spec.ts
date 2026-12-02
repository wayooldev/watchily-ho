import { test, expect } from "@playwright/test";

const PAGE_TIMEOUT = 60_000;

test("TV entry /tv shows pairing shell without Next 404", async ({ page }) => {
  const pageErrors: string[] = [];
  page.on("pageerror", (err) => {
    pageErrors.push(err.message);
  });

  await page.goto("/tv", {
    waitUntil: "domcontentloaded",
    timeout: PAGE_TIMEOUT,
  });

  await expect(page.getByRole("heading", { name: /watchily tv/i })).toBeVisible({
    timeout: PAGE_TIMEOUT,
  });
  await expect(page.getByText("This page could not be found.")).toHaveCount(0);
  await expect(page).not.toHaveURL(/standalone/);
  expect(pageErrors.filter((m) => /measureLayout/i.test(m))).toEqual([]);
});

test("webOS UA still lands on TV pairing entry", async ({ page }) => {
  await page.context().setExtraHTTPHeaders({
    "user-agent": "Mozilla/5.0 (Web0S; SmartTV)",
  });
  await page.goto("/tv", {
    waitUntil: "domcontentloaded",
    timeout: PAGE_TIMEOUT,
  });
  await expect(page.getByRole("heading", { name: /watchily tv/i })).toBeVisible({
    timeout: PAGE_TIMEOUT,
  });
  await expect(page).not.toHaveURL(/standalone/);
});
