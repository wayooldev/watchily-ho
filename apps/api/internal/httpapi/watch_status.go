package httpapi

import (
	"encoding/json"
	"net/http"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

func (s *Server) handleWatchStatusGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	rows, err := s.pool.Query(r.Context(), `
		SELECT title_id, status, updated_at FROM user_title_statuses WHERE user_id = $1
	`, userID)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
		return
	}
	defer rows.Close()
	out := map[string]string{}
	for rows.Next() {
		var titleID, status string
		var updated any
		if err := rows.Scan(&titleID, &status, &updated); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "scan"})
			return
		}
		out[titleID] = status
	}
	writeJSON(w, http.StatusOK, map[string]any{"statuses": out})
}

type watchStatusBody struct {
	TitleID string  `json:"title_id"`
	Status  *string `json:"status"`
}

func (s *Server) handleWatchStatusPut(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body watchStatusBody
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil || body.TitleID == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "title_id required"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	if body.Status == nil || *body.Status == "" {
		_, err := s.pool.Exec(r.Context(), `
			DELETE FROM user_title_statuses WHERE user_id=$1 AND title_id=$2
		`, userID, body.TitleID)
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "delete"})
			return
		}
		writeJSON(w, http.StatusOK, map[string]any{"ok": true, "cleared": true})
		return
	}
	_, err := s.pool.Exec(r.Context(), `
		INSERT INTO user_title_statuses (user_id, title_id, status, updated_at)
		VALUES ($1, $2, $3, now())
		ON CONFLICT (user_id, title_id) DO UPDATE
		SET status = EXCLUDED.status, updated_at = now()
	`, userID, body.TitleID, *body.Status)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "upsert"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true, "status": *body.Status})
}
