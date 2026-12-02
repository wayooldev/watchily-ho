package httpapi

import (
	"encoding/json"
	"net/http"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

var knownProviders = []map[string]string{
	{"id": "netflix", "name": "Netflix"},
	{"id": "disney_plus", "name": "Disney+"},
	{"id": "hbo_max", "name": "HBO Max"},
	{"id": "amazon_prime", "name": "Amazon Prime Video"},
	{"id": "apple_tv_plus", "name": "Apple TV+"},
	{"id": "paramount_plus", "name": "Paramount+"},
	{"id": "crunchyroll", "name": "Crunchyroll"},
}

func (s *Server) handleProvidersGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	rows, err := s.pool.Query(r.Context(), `SELECT provider_id FROM user_providers WHERE user_id = $1`, userID)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
		return
	}
	defer rows.Close()
	selected := make([]string, 0)
	for rows.Next() {
		var id string
		if err := rows.Scan(&id); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "scan"})
			return
		}
		selected = append(selected, id)
	}
	writeJSON(w, http.StatusOK, map[string]any{"providers": knownProviders, "selectedIds": selected})
}

func (s *Server) handleProvidersPut(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body struct {
		ProviderIDs []string `json:"providerIds"`
	}
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil || body.ProviderIDs == nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "providerIds must be an array"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	tx, err := s.pool.Begin(r.Context())
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "tx"})
		return
	}
	defer func() { _ = tx.Rollback(r.Context()) }()
	if _, err := tx.Exec(r.Context(), `DELETE FROM user_providers WHERE user_id = $1`, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "delete"})
		return
	}
	for _, id := range body.ProviderIDs {
		if id == "" {
			continue
		}
		if _, err := tx.Exec(r.Context(), `
			INSERT INTO user_providers (user_id, provider_id) VALUES ($1, $2)
			ON CONFLICT DO NOTHING
		`, userID, id); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "insert"})
			return
		}
	}
	if err := tx.Commit(r.Context()); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "commit"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
}
