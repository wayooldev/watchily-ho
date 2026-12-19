import fs from "node:fs";
import path from "node:path";
import type { APIRequestContext, Page } from "@playwright/test";
import { setupClerkTestingToken } from "@clerk/testing/playwright";

export const SEED_LIST_NAME = "E2E Seed List";
export const SEED_TITLE_ID = "1393701";
export const SEED_PROVIDERS = [
  "netflix",
  "disney_plus",
  "amazon_prime",
  "hbo_max",
] as const;

const tokenFile = path.join(process.cwd(), "playwright/.clerk/bearer.txt");

export function readBearerToken(): string {
  return fs.readFileSync(tokenFile, "utf8").trim();
}

export function bearerHeaders(token = readBearerToken()): Record<string, string> {
  return { Authorization: `Bearer ${token}` };
}

/** Refresh short-lived Clerk session JWT for API request tests. */
export async function refreshBearerToken(page: Page): Promise<string> {
  await setupClerkTestingToken({ page });
  await page.goto("/library", { waitUntil: "domcontentloaded" });
  await page.waitForFunction(() => Boolean(window.Clerk?.session), null, {
    timeout: 30_000,
  });
  const token = await page.evaluate(async () => {
    return (await window.Clerk?.session?.getToken()) ?? null;
  });
  if (!token) throw new Error("expected Clerk session JWT");
  fs.mkdirSync(path.dirname(tokenFile), { recursive: true });
  fs.writeFileSync(tokenFile, token, "utf8");
  return token;
}

export async function ensureSeedLibrary(
  request: APIRequestContext,
  headers: Record<string, string>,
): Promise<void> {
  const providers = await request.put("/api/profile/providers", {
    headers,
    data: { providerIds: [...SEED_PROVIDERS] },
  });
  if (providers.status() !== 200) {
    throw new Error(`seed providers failed: ${providers.status()}`);
  }

  const listsRes = await request.get("/api/lists", { headers });
  if (listsRes.status() !== 200) {
    throw new Error(`lists failed: ${listsRes.status()}`);
  }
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
    if (created.status() !== 200) {
      throw new Error(`create list failed: ${created.status()}`);
    }
    seed = (await created.json()) as {
      id: string;
      name: string;
      item_count: number;
    };
  }
  if ((seed.item_count ?? 0) < 1) {
    const item = await request.post(`/api/lists/${seed.id}/items`, {
      headers,
      data: { title_id: SEED_TITLE_ID, title_type: "movie" },
    });
    if (item.status() !== 200) {
      throw new Error(`seed item failed: ${item.status()}`);
    }
  }
}
