package httpapi

import (
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/config"
)

func TestCORSAllowsAuthorizationOnAllowlistedOrigin(t *testing.T) {
	srv := NewServer(config.Config{CORSOrigins: []string{"https://watchily.wayool.com"}}, Options{})
	req := httptest.NewRequest(http.MethodOptions, "/api/healthz", nil)
	req.Header.Set("Origin", "https://watchily.wayool.com")
	req.Header.Set("Access-Control-Request-Headers", "authorization,content-type")
	rec := httptest.NewRecorder()
	srv.Handler().ServeHTTP(rec, req)

	if rec.Header().Get("Access-Control-Allow-Origin") != "https://watchily.wayool.com" {
		t.Fatalf("allow-origin = %q", rec.Header().Get("Access-Control-Allow-Origin"))
	}
	allowed := rec.Header().Get("Access-Control-Allow-Headers")
	if !strings.Contains(strings.ToLower(allowed), "authorization") {
		t.Fatalf("allow-headers missing Authorization: %q", allowed)
	}
}

func TestCORSBlocksUnknownOrigin(t *testing.T) {
	srv := NewServer(config.Config{CORSOrigins: []string{"https://watchily.wayool.com"}}, Options{})
	req := httptest.NewRequest(http.MethodGet, "/healthz", nil)
	req.Header.Set("Origin", "https://evil.example")
	rec := httptest.NewRecorder()
	srv.Handler().ServeHTTP(rec, req)
	if rec.Header().Get("Access-Control-Allow-Origin") != "" {
		t.Fatalf("unexpected allow-origin %q", rec.Header().Get("Access-Control-Allow-Origin"))
	}
}
