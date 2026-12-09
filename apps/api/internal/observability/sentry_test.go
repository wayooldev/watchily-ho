package observability

import (
	"testing"

	"github.com/getsentry/sentry-go"
)

func TestScrubEventRemovesSensitiveRequestData(t *testing.T) {
	event := &sentry.Event{
		Message: "boom https://watchily.wayool.com/pair?token=invite-secret",
		User:    sentry.User{Email: "member@example.com", ID: "u1"},
		Contexts: map[string]sentry.Context{
			"request": {"authorization": "Bearer secret"},
		},
		Request: &sentry.Request{
			URL:         "https://api.watchily.wayool.com/api/titles/search?token=abc",
			Data:        `{"password":"test-password","email":"member@example.com"}`,
			Cookies:     "session=cookie-value",
			Headers:     map[string]string{"Authorization": "Bearer secret"},
			QueryString: "token=invite-secret",
		},
		Tags: map[string]string{"email": "x", "route": "search"},
		Exception: []sentry.Exception{{
			Value: "fail token=invite-secret",
		}},
	}

	out := scrubEvent(event, nil)
	if out == nil {
		t.Fatal("expected event")
	}
	if out.User.Email != "" {
		t.Fatalf("email leaked: %q", out.User.Email)
	}
	if out.Contexts != nil {
		t.Fatal("contexts should be cleared")
	}
	if out.Request.Data != "" || out.Request.Cookies != "" || out.Request.QueryString != "" {
		t.Fatalf("request sensitive fields remain: %+v", out.Request)
	}
	if out.Request.URL != "https://api.watchily.wayool.com/api/titles/search" {
		t.Fatalf("url not scrubbed: %q", out.Request.URL)
	}
	if _, ok := out.Tags["email"]; ok {
		t.Fatal("email tag should be dropped")
	}
	if out.Tags["route"] != "search" {
		t.Fatalf("route tag missing: %#v", out.Tags)
	}
}

func TestInitSentryNoopWithoutDSN(t *testing.T) {
	flush, err := InitSentry("", "development", "", nil)
	if err != nil {
		t.Fatalf("unexpected err: %v", err)
	}
	flush()
}
