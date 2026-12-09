package httpapi

import (
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/config"
)

func TestHealthz(t *testing.T) {
	srv := NewServer(config.Config{CORSOrigins: []string{"http://localhost:5173"}}, Options{})
	for _, path := range []string{"/healthz", "/api/healthz"} {
		t.Run(path, func(t *testing.T) {
			req := httptest.NewRequest(http.MethodGet, path, nil)
			rec := httptest.NewRecorder()
			srv.Handler().ServeHTTP(rec, req)

			if rec.Code != http.StatusOK {
				t.Fatalf("status = %d, want 200", rec.Code)
			}
			var body map[string]any
			if err := json.Unmarshal(rec.Body.Bytes(), &body); err != nil {
				t.Fatalf("json: %v", err)
			}
			if body["ok"] != true {
				t.Fatalf("ok = %v, want true", body["ok"])
			}
			if body["service"] != "watchily-api" {
				t.Fatalf("service = %v", body["service"])
			}
		})
	}
}
