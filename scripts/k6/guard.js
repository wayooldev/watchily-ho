const PROD_HOSTS = ["api.watchily.wayool.com", "watchily.wayool.com"];

export function hostFromBase(base) {
  const trimmed = String(base || "").trim().replace(/\/$/, "");
  const withoutScheme = trimmed.replace(/^[a-z][a-z0-9+.-]*:\/\//i, "");
  const hostPort = withoutScheme.split("/")[0] || "";
  return hostPort.split(":")[0].toLowerCase();
}

/** Empty string when the run may proceed. Production hosts need ALLOW_PROD_SMOKE=1. */
export function productionBlocked(base, allowProdSmoke) {
  const host = hostFromBase(base);
  const isProd = PROD_HOSTS.some((entry) => host === entry);
  if (isProd && String(allowProdSmoke) !== "1") {
    return `refusing production host ${host}; set ALLOW_PROD_SMOKE=1 for one iteration only`;
  }
  return "";
}

/** Empty string when the run is still a single-iteration smoke. */
export function stressBlocked(env) {
  const vus = Number(env.VUS || env.K6_VUS || "1");
  if (Number.isFinite(vus) && vus > 1) {
    return "smoke refuses VUS>1; this is not a load test";
  }
  if (env.DURATION || env.K6_DURATION || env.STAGES) {
    return "smoke refuses duration/stages; this is not a load test";
  }
  return "";
}

export function baseUrl() {
  const env = typeof __ENV !== "undefined" ? __ENV : {};
  return String(env.BASE_URL || "http://127.0.0.1:8080").replace(/\/$/, "");
}

export function assertSmokeOnly() {
  const env = typeof __ENV !== "undefined" ? __ENV : {};
  const stress = stressBlocked(env);
  if (stress) {
    throw new Error(stress);
  }
  const blocked = productionBlocked(baseUrl(), env.ALLOW_PROD_SMOKE);
  if (blocked) {
    throw new Error(blocked);
  }
}

export const smokeOptions = {
  scenarios: {
    smoke: {
      executor: "shared-iterations",
      vus: 1,
      iterations: 1,
      maxDuration: "30s",
    },
  },
  thresholds: {
    http_req_failed: ["rate==0"],
    checks: ["rate==1"],
  },
};
