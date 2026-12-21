import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { describe, expect, test } from "vitest";

import { productionBlocked, stressBlocked } from "../../../scripts/k6/guard.js";

const repoRoot = resolve(import.meta.dirname, "../../..");

function readRepo(path: string) {
  return readFileSync(resolve(repoRoot, path), "utf8");
}

describe("vercel security headers", () => {
  const vercel = JSON.parse(readRepo("apps/web/vercel.json")) as {
    headers: { source: string; headers: { key: string; value: string }[] }[];
    rewrites: { source: string; destination: string }[];
  };
  const document = vercel.headers.find((entry) => entry.source === "/(.*)");
  const csp = document?.headers.find(
    (header) => header.key === "Content-Security-Policy",
  )?.value;

  test("CSP allows Watchily API, Clerk, Sentry, PostHog, and Google Fonts", () => {
    expect(csp).toBeTruthy();
    expect(csp).toContain("https://api.watchily.wayool.com");
    expect(csp).toContain("https://*.clerk.accounts.dev");
    expect(csp).toContain("https://*.clerk.com");
    expect(csp).toContain("https://challenges.cloudflare.com");
    expect(csp).toContain("wss://*.clerk.accounts.dev");
    expect(csp).toContain("https://*.ingest.sentry.io");
    expect(csp).toContain("https://*.ingest.us.sentry.io");
    expect(csp).toContain("https://us.i.posthog.com");
    expect(csp).toContain("https://eu.i.posthog.com");
    expect(csp).toContain("https://*.posthog.com");
    expect(csp).toContain("https://fonts.googleapis.com");
    expect(csp).toContain("https://fonts.gstatic.com");
    expect(csp).toContain("http://127.0.0.1:8080");
    expect(csp).toContain("http://localhost:8080");
    expect(csp).toContain("object-src 'none'");
    expect(csp).toContain("frame-ancestors 'none'");
  });

  test("companion security headers are present", () => {
    const headers = Object.fromEntries(
      (document?.headers ?? []).map((header) => [header.key, header.value]),
    );
    expect(headers["X-Content-Type-Options"]).toBe("nosniff");
    expect(headers["X-Frame-Options"]).toBe("DENY");
    expect(headers["Referrer-Policy"]).toBe("strict-origin-when-cross-origin");
    expect(headers["Permissions-Policy"]).toContain("camera=()");
    expect(headers["Strict-Transport-Security"]).toContain("max-age=63072000");
  });

  test("API and TV rewrites stay", () => {
    expect(vercel.rewrites).toEqual(
      expect.arrayContaining([
        {
          source: "/api/:path*",
          destination: "https://api.watchily.wayool.com/api/:path*",
        },
        { source: "/tv", destination: "/tv.html" },
      ]),
    );
  });

  test("Vercel install and build run Bun 1.5.0 through the helper", () => {
    const config = JSON.parse(readRepo("apps/web/vercel.json")) as {
      installCommand: string;
      buildCommand: string;
    };
    expect(config.installCommand).toBe(
      "cd ../.. && bash scripts/vercel-bun.sh install --frozen-lockfile",
    );
    expect(config.buildCommand).toBe(
      "bash ../../scripts/vercel-bun.sh run build",
    );
    expect(readRepo("scripts/vercel-bun.sh")).toContain('PIN="1.5.0"');
  });
});

describe("docs/OPS.md", () => {
  const doc = readRepo("docs/OPS.md");

  test("publishes SLOs, health URLs, uptime, Sentry email, PostHog, and k6", () => {
    expect(doc).toContain("99.5%");
    expect(doc).toContain("800 ms");
    expect(doc).toContain("http://127.0.0.1:8080/healthz");
    expect(doc).toContain("http://127.0.0.1:8080/api/healthz");
    expect(doc).toContain("https://api.watchily.wayool.com/healthz");
    expect(doc).toContain("https://api.watchily.wayool.com/api/healthz");
    expect(doc).toContain("https://watchily.wayool.com/");
    expect(doc).toContain("Do not create a new monitoring organization");
    expect(doc).toContain("Do not create a new Sentry organization");
    expect(doc).toContain("app:wat");
    expect(doc).toContain("Do not create a new PostHog organization");
    expect(doc).toContain("k6 run scripts/k6/smoke-health.js");
    expect(doc).toContain("k6 run scripts/k6/smoke-routes.js");
    expect(doc).toContain("ALLOW_PROD_SMOKE");
  });
});

describe("k6 smoke guard", () => {
  const health = readRepo("scripts/k6/smoke-health.js");
  const routes = readRepo("scripts/k6/smoke-routes.js");
  const combined = `${health}\n${routes}`;

  test("refuses production and extra load", () => {
    expect(productionBlocked("http://127.0.0.1:8080", undefined)).toBe("");
    expect(
      productionBlocked("https://api.watchily.wayool.com", undefined),
    ).toContain("refusing production host");
    expect(productionBlocked("https://api.watchily.wayool.com", "1")).toBe("");
    expect(
      productionBlocked("https://watchily.wayool.com/tv", undefined),
    ).toContain("refusing production host");
    expect(
      productionBlocked(
        "https://api.watchily.wayool.com.evil.example",
        undefined,
      ),
    ).toBe("");
    expect(stressBlocked({ VUS: "2" })).toContain("VUS>1");
    expect(stressBlocked({ DURATION: "10m" })).toContain("duration/stages");
    expect(stressBlocked({})).toBe("");
  });

  test("scripts stay on safe routes and one iteration", () => {
    expect(combined).toContain('"/healthz"');
    expect(combined).toContain('"/api/healthz"');
    expect(routes).toContain("/api/openapi.json");
    expect(routes).toContain("/api/lists");
    expect(routes).toContain("401");
    expect(combined).not.toContain("/api/titles/search");
    expect(combined).not.toContain("/api/titles/popular");
    expect(combined).not.toContain("/api/webhooks");
    expect(combined).not.toContain("/api/auth/pair");
    expect(readRepo("scripts/k6/guard.js")).toContain("vus: 1");
    expect(readRepo("scripts/k6/guard.js")).toContain("iterations: 1");
    expect(readRepo("scripts/k6/guard.js")).toContain("ALLOW_PROD_SMOKE");
  });
});

describe("PWA unsigned launch", () => {
  test("manifest start_url is the landing", () => {
    const manifest = JSON.parse(
      readRepo("apps/web/public/manifest.webmanifest"),
    ) as { start_url: string };
    expect(manifest.start_url).toBe("/");
  });

  test("signed-out library redirects to the landing", () => {
    expect(readRepo("apps/web/src/pages/LibraryPage.tsx")).toContain(
      '<Navigate to="/" replace />',
    );
  });
});

describe("PWA poster images", () => {
  test("service worker leaves cross-origin posters to the browser", () => {
    const sw = readRepo("apps/web/public/sw.js");
    expect(sw).toContain('const VERSION = "v9-vite"');
    expect(sw).toContain("if (sameOrigin && isImageRequest(request, url))");
    expect(sw).not.toMatch(/if \(isImageRequest\(request, url\)\)/);
  });
});
