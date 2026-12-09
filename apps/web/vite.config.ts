import path from "node:path";
import { fileURLToPath } from "node:url";
import { sentryVitePlugin } from "@sentry/vite-plugin";
import tailwindcss from "@tailwindcss/vite";
import react from "@vitejs/plugin-react";
import { defineConfig, loadEnv } from "vite";

const rootDir = path.dirname(fileURLToPath(import.meta.url));

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, rootDir, "");
  const proxyTarget =
    env.VITE_API_PROXY_TARGET || "http://127.0.0.1:8080";
  const sentryOrg = env.SENTRY_ORG;
  const sentryProject = env.SENTRY_PROJECT;
  const sentryAuthToken = env.SENTRY_AUTH_TOKEN;

  return {
    plugins: [
      react(),
      tailwindcss(),
      ...(sentryAuthToken && sentryOrg && sentryProject
        ? [
            sentryVitePlugin({
              org: sentryOrg,
              project: sentryProject,
              authToken: sentryAuthToken,
            }),
          ]
        : []),
    ],
    resolve: {
      alias: {
        "@": path.resolve(rootDir, "src"),
        "next/link": path.resolve(rootDir, "src/shims/next-link.tsx"),
        "next/navigation": path.resolve(rootDir, "src/shims/next-navigation.ts"),
        "next/image": path.resolve(rootDir, "src/shims/next-image.tsx"),
        "next/script": path.resolve(rootDir, "src/shims/next-script.tsx"),
        "next-intl/server": path.resolve(rootDir, "src/shims/next-intl-server.ts"),
        "next-intl": path.resolve(rootDir, "src/shims/next-intl.tsx"),
        next: path.resolve(rootDir, "src/shims/next-empty.ts"),
        "nuqs/adapters/next/app": "nuqs/adapters/react-router/v7",
      },
    },
    build: {
      sourcemap: Boolean(sentryAuthToken),
      rollupOptions: {
        input: {
          main: path.resolve(rootDir, "index.html"),
          tv: path.resolve(rootDir, "tv.html"),
        },
      },
    },
    server: {
      proxy: {
        "/api": {
          target: proxyTarget,
          changeOrigin: true,
        },
      },
    },
  };
});
