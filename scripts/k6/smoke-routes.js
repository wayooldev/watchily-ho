import http from "k6/http";
import { check, fail } from "k6";
import { assertSmokeOnly, baseUrl, smokeOptions } from "./guard.js";

export const options = smokeOptions;

export function setup() {
  assertSmokeOnly();
  return { base: baseUrl() };
}

function assertHealth(res, path) {
  const ok = check(res, {
    [`${path} status 200`]: (r) => r.status === 200,
    [`${path} body`]: (r) => {
      try {
        const body = r.json();
        return body.ok === true && body.service === "watchily-api";
      } catch {
        return false;
      }
    },
  });
  if (!ok) {
    fail(`${path} health check failed`);
  }
}

export default function (data) {
  assertHealth(http.get(`${data.base}/healthz`), "/healthz");
  assertHealth(http.get(`${data.base}/api/healthz`), "/api/healthz");

  const spec = http.get(`${data.base}/api/openapi.json`);
  const specOk = check(spec, {
    "openapi 200": (r) => r.status === 200,
    "openapi lists health": (r) => String(r.body).includes('"/healthz"'),
  });
  if (!specOk) {
    fail("openapi smoke failed");
  }

  const lists = http.get(`${data.base}/api/lists`, { headers: {} });
  const listsOk = check(lists, {
    "lists unauthenticated is 401": (r) => r.status === 401,
  });
  if (!listsOk) {
    fail("unauthenticated lists smoke failed");
  }
}
