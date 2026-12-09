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
}
