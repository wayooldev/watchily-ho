package httpapi

import (
	"encoding/json"
	"net/http"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

type profileRow struct {
	ID                  string  `json:"id"`
	Email               *string `json:"email"`
	DisplayName         *string `json:"display_name"`
	AvatarURL           *string `json:"avatar_url"`
	CountryCode         *string `json:"country_code"`
	LibraryStatusFilter string  `json:"library_status_filter"`
	LibraryTitleSort    string  `json:"library_title_sort"`
}

func (s *Server) handleProfileGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	var p profileRow
	err := s.pool.QueryRow(r.Context(), `
		SELECT id, email, display_name, avatar_url, country_code,
		       library_status_filter, library_title_sort
		FROM profiles WHERE id = $1
	`, userID).Scan(
		&p.ID, &p.Email, &p.DisplayName, &p.AvatarURL, &p.CountryCode,
		&p.LibraryStatusFilter, &p.LibraryTitleSort,
	)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
		return
	}
	writeJSON(w, http.StatusOK, p)
}

type profilePatch struct {
	DisplayName         *string `json:"display_name"`
	CountryCode         *string `json:"country_code"`
	LibraryStatusFilter *string `json:"library_status_filter"`
	LibraryTitleSort    *string `json:"library_title_sort"`
}

func (s *Server) handleProfilePatch(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body profilePatch
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid json"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	_, err := s.pool.Exec(r.Context(), `
		UPDATE profiles SET
		  display_name = COALESCE($2, display_name),
		  country_code = COALESCE($3, country_code),
		  library_status_filter = COALESCE($4, library_status_filter),
		  library_title_sort = COALESCE($5, library_title_sort),
		  updated_at = now()
		WHERE id = $1
	`, userID, body.DisplayName, body.CountryCode, body.LibraryStatusFilter, body.LibraryTitleSort)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "update"})
		return
	}
	s.handleProfileGet(w, r)
}
