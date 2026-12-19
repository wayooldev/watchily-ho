import { config as loadDotenv } from "dotenv";
import { defineConfig, devices } from "@playwright/test";
import path from "node:path";

// Prefer `.env.test` (gitignored credentials), then fall back to `.env.local`.
loadDotenv({ path: path.resolve(process.cwd(), ".env.test") });
loadDotenv({ path: path.resolve(process.cwd(), ".env.local") });
loadDotenv({ path: path.resolve(process.cwd(), "apps/web/.env.local") });

// Prefer Vite publishable key; keep Next-era aliases for existing secrets.
if (
  !process.env.CLERK_PUBLISHABLE_KEY &&
  (process.env.VITE_CLERK_PUBLISHABLE_KEY ||
    process.env.NEXT_PUBLIC_CLERK_PUBLISHABLE_KEY)
) {
  process.env.CLERK_PUBLISHABLE_KEY =
    process.env.VITE_CLERK_PUBLISHABLE_KEY ||
    process.env.NEXT_PUBLIC_CLERK_PUBLISHABLE_KEY;
}
if (
  !process.env.VITE_CLERK_PUBLISHABLE_KEY &&
  process.env.CLERK_PUBLISHABLE_KEY
) {
  process.env.VITE_CLERK_PUBLISHABLE_KEY = process.env.CLERK_PUBLISHABLE_KEY;
}

const port = process.env.PW_PORT || "5173";
const baseURL = process.env.PLAYWRIGHT_BASE_URL || `http://127.0.0.1:${port}`;
const authFile = path.join(process.cwd(), "playwright/.clerk/user.json");
const hasClerkAuthSecrets = Boolean(
  process.env.E2E_CLERK_USER_EMAIL && process.env.CLERK_SECRET_KEY,
);
const useExternalServer = Boolean(process.env.PLAYWRIGHT_BASE_URL);

export default defineConfig({
  testDir: "e2e",
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: 1,
  reporter: process.env.CI ? "github" : "list",
  timeout: 60_000,
  use: {
    baseURL,
    trace: "on-first-retry",
  },
  projects: [
    {
      name: "setup",
      testMatch: /global\.setup\.ts/,
    },
    {
      name: "setup-auth",
      testMatch: /auth\.setup\.ts/,
      dependencies: ["setup"],
    },
    {
      name: "chromium",
      use: { ...devices["Desktop Chrome"] },
      testIgnore: [
        /global\.setup\.ts/,
        /auth\.setup\.ts/,
        /auth\.authenticated\.spec\.ts/,
        /library-search\.authenticated\.spec\.ts/,
        /observability\.spec\.ts/,
      ],
      dependencies: ["setup"],
    },
    ...(hasClerkAuthSecrets
      ? [
          {
            name: "chromium-authenticated",
            use: {
              ...devices["Desktop Chrome"],
              storageState: authFile,
            },
            testMatch:
              /(auth\.authenticated|library-search\.authenticated)\.spec\.ts/,
            dependencies: ["setup-auth"],
          },
        ]
      : []),
  ],
  ...(!useExternalServer && {
    webServer: {
      command: `bun run --cwd apps/web dev -- --host 127.0.0.1 --port ${port}`,
      url: baseURL,
      reuseExistingServer:
        process.env.PW_REUSE_SERVER === "1" || !process.env.CI,
      timeout: 180_000,
      env: {
        ...process.env,
        VITE_CLERK_PUBLISHABLE_KEY:
          process.env.VITE_CLERK_PUBLISHABLE_KEY ||
          process.env.CLERK_PUBLISHABLE_KEY ||
          "",
        VITE_CLERK_SIGN_IN_URL: "/sign-in",
        VITE_CLERK_SIGN_UP_URL: "/sign-up",
        VITE_API_PROXY_TARGET:
          process.env.VITE_API_PROXY_TARGET ||
          "https://api.watchily.wayool.com",
        VITE_SITE_URL: process.env.VITE_SITE_URL || baseURL,
      },
    },
  }),
});
