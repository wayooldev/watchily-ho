import { readFileSync, writeFileSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { tmpdir } from "node:os";
import { join } from "node:path";

const env = readFileSync(".env.local", "utf8");
const secret = env
  .split(/\r?\n/)
  .find((l) => l.startsWith("CLERK_SECRET_KEY="))
  ?.slice("CLERK_SECRET_KEY=".length)
  .trim()
  .replace(/^["']|["']$/g, "");

if (!secret) {
  console.error("missing CLERK_SECRET_KEY");
  process.exit(1);
}

const remote = `
set -e
if grep -q '^CLERK_SECRET_KEY=' /opt/watchily/.env; then
  sed -i 's|^CLERK_SECRET_KEY=.*|CLERK_SECRET_KEY=${secret}|' /opt/watchily/.env
else
  printf '\\nCLERK_SECRET_KEY=${secret}\\n' >> /opt/watchily/.env
fi
grep -q '^CLERK_SECRET_KEY=.' /opt/watchily/.env && echo clerk_secret_present
`;

const scriptPath = join(tmpdir(), "watchily-push-clerk.sh");
writeFileSync(scriptPath, remote.replace(/\r\n/g, "\n"), { mode: 0o700 });
const r = spawnSync(
  "scp",
  ["-o", "BatchMode=yes", scriptPath, "hetzner:/tmp/watchily-push-clerk.sh"],
  { stdio: "inherit" },
);
if (r.status !== 0) process.exit(r.status ?? 1);
const r2 = spawnSync(
  "ssh",
  [
    "-o",
    "BatchMode=yes",
    "hetzner",
    "sed -i 's/\\r$//' /tmp/watchily-push-clerk.sh && bash /tmp/watchily-push-clerk.sh && rm -f /tmp/watchily-push-clerk.sh",
  ],
  { stdio: "inherit" },
);
process.exit(r2.status ?? 1);
