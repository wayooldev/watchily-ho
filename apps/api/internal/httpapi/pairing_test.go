package httpapi

import (
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/config"
)

func TestPairStartRequiresDB(t *testing.T) {
	srv := NewServer(config.Config{CORSOrigins: []string{"*"}}, Options{})
	req := httptest.NewRequest(http.MethodPost, "/api/auth/pair/start", nil)
	rec := httptest.NewRecorder()
	srv.Handler().ServeHTTP(rec, req)
	// Without DB the route is not registered.
	if rec.Code == http.StatusOK {
		t.Fatalf("unexpected 200 without DB")
	}
}

func TestOpenAPIListsCriticalPaths(t *testing.T) {
	srv := NewServer(config.Config{}, Options{})
	req := httptest.NewRequest(http.MethodGet, "/api/openapi.json", nil)
	rec := httptest.NewRecorder()
	srv.Handler().ServeHTTP(rec, req)
	if rec.Code != http.StatusOK {
		t.Fatalf("status=%d", rec.Code)
	}
	var doc map[string]any
	if err := json.Unmarshal(rec.Body.Bytes(), &doc); err != nil {
		t.Fatal(err)
	}
	paths, _ := doc["paths"].(map[string]any)
	for _, p := range []string{"/api/lists", "/api/auth/pair/start", "/api/titles/search", "/api/webhooks/clerk"} {
		if _, ok := paths[p]; !ok {
			t.Fatalf("missing path %s", p)
		}
	}
}
