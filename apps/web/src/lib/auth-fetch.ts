type TokenGetter = () => Promise<string | null | undefined>;

let tokenGetter: TokenGetter | null = null;
let nativeFetch: typeof fetch | null = null;

export function registerAuthTokenGetter(getter: TokenGetter) {
  tokenGetter = getter;
}

function stripNextInit(init?: RequestInit): RequestInit | undefined {
  if (!init) return init;
  const { next: _next, ...rest } = init as RequestInit & { next?: unknown };
  return rest;
}

export async function authFetch(
  input: RequestInfo | URL,
  init?: RequestInit,
): Promise<Response> {
  const base = nativeFetch ?? fetch.bind(globalThis);
  const headers = new Headers(stripNextInit(init)?.headers ?? init?.headers);
  const url =
    typeof input === "string"
      ? input
      : input instanceof URL
        ? input.href
        : input.url;
  const isApi =
    url.startsWith("/api/") ||
    url.includes("/api/") ||
    url.startsWith(window.location.origin + "/api/");

  if (isApi && tokenGetter && !headers.has("Authorization")) {
    const token = await tokenGetter();
    if (token) headers.set("Authorization", `Bearer ${token}`);
  }

  return base(input, {
    ...stripNextInit(init),
    headers,
  });
}

/** Patch window.fetch so legacy components keep calling fetch("/api/...") */
export function installAuthFetchPatch() {
  if (typeof window === "undefined") return;
  if (nativeFetch) return;
  nativeFetch = window.fetch.bind(window);
  window.fetch = ((input: RequestInfo | URL, init?: RequestInit) =>
    authFetch(input, init)) as typeof fetch;
}
