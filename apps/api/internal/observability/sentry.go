package observability

import (
	"log/slog"
	"net/http"
	"net/url"
	"regexp"
	"strings"
	"time"

	"github.com/getsentry/sentry-go"
	sentryhttp "github.com/getsentry/sentry-go/http"
)

var queryParamSecret = regexp.MustCompile(`(?i)([?&](?:token|password|email|credential|code|invite)=)[^&#\s]+`)

// InitSentry configures the Go SDK. Missing/placeholder DSN is a no-op.
func InitSentry(dsn, environment, release string, logger *slog.Logger) (flush func(), err error) {
	dsn = strings.TrimSpace(dsn)
	if dsn == "" || strings.Contains(dsn, "placeholder") {
		return func() {}, nil
	}
	if environment == "" {
		environment = "development"
	}

	err = sentry.Init(sentry.ClientOptions{
		Dsn:              dsn,
		Environment:      environment,
		Release:          strings.TrimSpace(release),
		SendDefaultPII:   false,
		EnableTracing:    true,
		TracesSampleRate: sampleRate(environment),
		BeforeSend:       scrubEvent,
		BeforeSendTransaction: func(event *sentry.Event, hint *sentry.EventHint) *sentry.Event {
			return scrubEvent(event, hint)
		},
	})
	if err != nil {
		return nil, err
	}
	if logger != nil {
		logger.Info("sentry enabled", "environment", environment)
	}
	return func() {
		sentry.Flush(2 * time.Second)
	}, nil
}

func sampleRate(environment string) float64 {
	if environment == "production" {
		return 0.15
	}
	return 0.5
}

// HTTPMiddleware recovers panics and attaches request context (scrubbed in BeforeSend).
func HTTPMiddleware(next http.Handler) http.Handler {
	if sentry.CurrentHub().Client() == nil {
		return next
	}
	return sentryhttp.New(sentryhttp.Options{
		Repanic:         true,
		WaitForDelivery: false,
		Timeout:         2 * time.Second,
	}).Handle(next)
}

func scrubEvent(event *sentry.Event, _ *sentry.EventHint) *sentry.Event {
	if event == nil {
		return nil
	}

	event.User = sentry.User{}
	event.Breadcrumbs = nil
	event.Contexts = nil

	if event.Request != nil {
		event.Request.Data = ""
		event.Request.Cookies = ""
		event.Request.Headers = nil
		event.Request.Env = nil
		event.Request.QueryString = ""
		if event.Request.URL != "" {
			event.Request.URL = stripQuery(event.Request.URL)
		}
	}

	if event.Message != "" {
		event.Message = scrubText(event.Message)
	}
	for i := range event.Exception {
		event.Exception[i].Value = scrubText(event.Exception[i].Value)
	}

	if event.Tags != nil {
		cleaned := make(map[string]string, len(event.Tags))
		for k, v := range event.Tags {
			if sensitiveKey(k) || k == "url" {
				continue
			}
			cleaned[k] = scrubText(v)
		}
		event.Tags = cleaned
	}

	return event
}

func stripQuery(raw string) string {
	u, err := url.Parse(raw)
	if err != nil {
		if i := strings.IndexByte(raw, '?'); i >= 0 {
			return raw[:i]
		}
		return raw
	}
	u.RawQuery = ""
	u.Fragment = ""
	return u.String()
}

func scrubText(value string) string {
	value = queryParamSecret.ReplaceAllString(value, "${1}[Filtered]")
	parts := strings.Fields(value)
	for i, part := range parts {
		if strings.HasPrefix(part, "http://") || strings.HasPrefix(part, "https://") {
			parts[i] = stripQuery(part)
		}
	}
	return strings.Join(parts, " ")
}

func sensitiveKey(key string) bool {
	k := strings.ToLower(key)
	for _, part := range []string{
		"password", "credential", "secret", "token", "cookie",
		"authorization", "email", "invite", "note", "kek",
	} {
		if strings.Contains(k, part) {
			return true
		}
	}
	return false
}
