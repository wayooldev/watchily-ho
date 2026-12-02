package httpapi

import (
	"encoding/json"
	"net/http"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

func (s *Server) handlePushSubscribe(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body struct {
		Endpoint  string `json:"endpoint"`
		Keys      struct {
			P256dh string `json:"p256dh"`
			Auth   string `json:"auth"`
		} `json:"keys"`
		UserAgent string `json:"userAgent"`
	}
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil || body.Endpoint == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "endpoint required"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	_, err := s.pool.Exec(r.Context(), `
		INSERT INTO push_subscriptions (user_id, endpoint, p256dh, auth, user_agent)
		VALUES ($1, $2, $3, $4, $5)
		ON CONFLICT (endpoint) DO UPDATE SET
		  user_id = EXCLUDED.user_id,
		  p256dh = EXCLUDED.p256dh,
		  auth = EXCLUDED.auth,
		  user_agent = EXCLUDED.user_agent,
		  updated_at = now()
	`, userID, body.Endpoint, body.Keys.P256dh, body.Keys.Auth, body.UserAgent)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "upsert"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
}

func (s *Server) handlePushTest(w http.ResponseWriter, r *http.Request) {
	_, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true, "note": "web-push send deferred; subscription stored"})
}

func (s *Server) handlePushAndroid(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body map[string]any
	_ = json.NewDecoder(r.Body).Decode(&body)
	writeJSON(w, http.StatusOK, map[string]any{"ok": true, "userId": userID, "received": body != nil})
}
