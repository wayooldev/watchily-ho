import { readFileSync, writeFileSync } from "node:fs";
import { spawnSync } from "node:child_process";
import { tmpdir } from "node:os";
import { join } from "node:path";

const env = readFileSync(".env.local", "utf8");
const key = env
  .split(/\r?\n/)
  .find((l) => l.startsWith("WATCHMODE_API_KEY="))
  ?.slice("WATCHMODE_API_KEY=".length)
  .trim()
  .replace(/^["']|["']$/g, "");

if (!key) {
  console.error("missing WATCHMODE_API_KEY");
  process.exit(1);
}

const remote = `
set -e
if grep -q '^WATCHMODE_API_KEY=' /opt/watchily/.env; then
  sed -i 's|^WATCHMODE_API_KEY=.*|WATCHMODE_API_KEY=${key}|' /opt/watchily/.env
else
  printf '\\nWATCHMODE_API_KEY=${key}\\n' >> /opt/watchily/.env
fi
echo watchmode_present
docker restart watchily-api watchily-worker >/dev/null
sleep 2
curl -sS http://127.0.0.1:8090/healthz
echo
`;

const scriptPath = join(tmpdir(), "watchily-push-watchmode.sh");
writeFileSync(scriptPath, remote.replace(/\r\n/g, "\n"), { mode: 0o700 });
spawnSync("scp", ["-o", "BatchMode=yes", scriptPath, "hetzner:/tmp/watchily-push-watchmode.sh"], {
  stdio: "inherit",
});
const r = spawnSync(
  "ssh",
  [
    "-o",
    "BatchMode=yes",
    "hetzner",
    "sed -i 's/\\r$//' /tmp/watchily-push-watchmode.sh && bash /tmp/watchily-push-watchmode.sh && rm -f /tmp/watchily-push-watchmode.sh",
  ],
  { stdio: "inherit" },
);
process.exit(r.status ?? 1);
