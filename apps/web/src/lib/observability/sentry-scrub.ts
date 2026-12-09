/** Loose event shape so scrubbing works across Sentry SDK versions. */
export type ScrubbableSentryEvent = Record<string, unknown> & {
  message?: string;
  request?: {
    url?: string;
    data?: unknown;
    cookies?: unknown;
    headers?: unknown;
    query_string?: unknown;
  };
  user?: unknown;
  breadcrumbs?: unknown[];
  extra?: Record<string, unknown>;
  contexts?: Record<string, unknown>;
  tags?: Record<string, unknown>;
  exception?: {
    values?: Array<{ value?: string; [key: string]: unknown }>;
  };
};

const SENSITIVE_KEY =
  /password|credential|secret|token|cookie|authorization|email|invite|note|kek/i;

function scrubText(value: string): string {
  return value
    .replace(
      /([?&](?:token|password|email|credential|code|invite)=)[^&#\s]+/gi,
      "$1[Filtered]",
    )
    .replace(/https?:\/\/[^\s?]+(?:\?[^\s]*)?/gi, (url) => url.split("?")[0]);
}

/** Strip auth/PII fields before an event leaves the browser. */
export function scrubSentryEvent(
  event: ScrubbableSentryEvent,
): ScrubbableSentryEvent | null {
  if (event.request) {
    event.request = {
      ...event.request,
      data: undefined,
      cookies: undefined,
      headers: undefined,
      query_string: undefined,
      url: event.request.url?.split("?")[0],
    };
  }

  event.user = undefined;
  event.breadcrumbs = [];
  event.extra = undefined;

  if (event.message) {
    event.message = scrubText(event.message);
  }

  if (event.exception?.values) {
    event.exception.values = event.exception.values.map((exception) => ({
      ...exception,
      value: exception.value ? scrubText(exception.value) : exception.value,
    }));
  }

  if (event.contexts) {
    const contexts = { ...event.contexts };
    delete contexts.request;
    event.contexts = contexts;
  }

  if (event.tags) {
    event.tags = Object.fromEntries(
      Object.entries(event.tags).filter(
        ([key]) => !SENSITIVE_KEY.test(key) && key !== "url",
      ),
    );
  }

  return event;
}
