package httpapi

import (
	"encoding/json"
	"net/http"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

func (s *Server) handleLibraryPrefsGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	var statusFilter, titleSort string
	if err := s.pool.QueryRow(r.Context(), `
		SELECT library_status_filter, library_title_sort FROM profiles WHERE id = $1
	`, userID).Scan(&statusFilter, &titleSort); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
		return
	}
	if statusFilter != "watching" && statusFilter != "finished" {
		statusFilter = "all"
	}
	if titleSort != "asc" && titleSort != "desc" {
		titleSort = "custom"
	}
	writeJSON(w, http.StatusOK, map[string]string{
		"statusFilter": statusFilter,
		"titleSort":    titleSort,
	})
}

func (s *Server) handleLibraryPrefsPatch(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body struct {
		StatusFilter *string `json:"statusFilter"`
		TitleSort    *string `json:"titleSort"`
	}
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid json"})
		return
	}
	if body.StatusFilter == nil && body.TitleSort == nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "No fields to update"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	_, err := s.pool.Exec(r.Context(), `
		UPDATE profiles SET
		  library_status_filter = COALESCE($2, library_status_filter),
		  library_title_sort = COALESCE($3, library_title_sort),
		  updated_at = now()
		WHERE id = $1
	`, userID, body.StatusFilter, body.TitleSort)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "update"})
		return
	}
	s.handleLibraryPrefsGet(w, r)
}
