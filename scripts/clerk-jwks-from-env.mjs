import { readFileSync } from "node:fs";

const env = readFileSync(".env.local", "utf8");
const pk = env
  .split(/\r?\n/)
  .find((l) => l.startsWith("NEXT_PUBLIC_CLERK_PUBLISHABLE_KEY="))
  ?.split("=")
  .slice(1)
  .join("=")
  ?.trim()
  .replace(/^["']|["']$/g, "");

if (!pk) {
  console.error("missing NEXT_PUBLIC_CLERK_PUBLISHABLE_KEY");
  process.exit(1);
}

const body = pk.replace(/^pk_(test|live)_/, "");
const decoded = Buffer.from(
  body.replace(/-/g, "+").replace(/_/g, "/"),
  "base64",
).toString("utf8");
// Often looks like: "<frontend-api>$" or similar
const host = decoded.replace(/[^a-zA-Z0-9.-]/g, "").replace(/\$$/, "");
if (!host.includes(".")) {
  console.error("could not parse frontend API from publishable key");
  process.exit(1);
}
const issuer = `https://${host}`;
console.log(`CLERK_ISSUER=${issuer}`);
console.log(`CLERK_JWKS_URL=${issuer}/.well-known/jwks.json`);
