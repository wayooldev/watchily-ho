import { describe, expect, test } from "bun:test";

import { scrubSentryEvent } from "./sentry-scrub";

describe("scrubSentryEvent", () => {
  test("removes tokens, auth headers, and raw request data", () => {
    const event = scrubSentryEvent({
      request: {
        url: "https://watchily.wayool.com/pair?token=invite-secret",
        data: { email: "member@example.com", password: "test-password" },
        cookies: { session: "cookie-value" },
        headers: { authorization: "Bearer secret" },
        query_string: "token=invite-secret",
      },
      user: { id: "opaque-user", email: "member@example.com" },
      extra: { authorization: "Bearer secret" },
      breadcrumbs: [{ message: "copied token" }],
      tags: { email: "x", route: "search" },
      message: "boom https://watchily.wayool.com/x?token=invite-secret",
    });

    const serialized = JSON.stringify(event);
    expect(serialized).not.toContain("member@example.com");
    expect(serialized).not.toContain("test-password");
    expect(serialized).not.toContain("invite-secret");
    expect(serialized).not.toContain("cookie-value");
    expect(event?.request?.url).toBe("https://watchily.wayool.com/pair");
    expect(event?.request?.data).toBeUndefined();
    expect(event?.breadcrumbs).toEqual([]);
    expect(event?.tags).toEqual({ route: "search" });
  });
});
