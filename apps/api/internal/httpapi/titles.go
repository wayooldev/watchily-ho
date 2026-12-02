package httpapi

import (
	"net/http"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

func (s *Server) handleTitlesSearch(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	q := r.URL.Query().Get("q")
	if q == "" {
		writeJSON(w, http.StatusOK, map[string]any{"titles": []any{}, "totalCount": 0})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	country := r.URL.Query().Get("country")
	if country == "" {
		_ = s.pool.QueryRow(r.Context(), `SELECT COALESCE(country_code, 'MX') FROM profiles WHERE id=$1`, userID).Scan(&country)
	}
	titles, err := s.streaming.Search(r.Context(), q, r.URL.Query().Get("type"), country)
	if err != nil {
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "search failed"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"titles": titles, "totalCount": len(titles)})
}

func (s *Server) handleTitlesPopular(w http.ResponseWriter, r *http.Request) {
	_, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	// Watchmode autocomplete with empty popular fallback — keep contract stable.
	titles, err := s.streaming.Search(r.Context(), "a", "", "MX")
	if err != nil {
		writeJSON(w, http.StatusOK, map[string]any{"titles": []any{}})
		return
	}
	if len(titles) > 24 {
		titles = titles[:24]
	}
	writeJSON(w, http.StatusOK, map[string]any{"titles": titles})
}

func (s *Server) handleTitleGet(w http.ResponseWriter, r *http.Request) {
	_, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	id := r.PathValue("id")
	details, err := s.streaming.Details(r.Context(), id)
	if err != nil {
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "details failed"})
		return
	}
	writeJSON(w, http.StatusOK, details)
}

func (s *Server) handleTitleSources(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	id := r.PathValue("id")
	country := r.URL.Query().Get("country")
	if country == "" {
		_ = s.pool.QueryRow(r.Context(), `SELECT COALESCE(country_code, 'MX') FROM profiles WHERE id=$1`, userID).Scan(&country)
	}
	sources, err := s.streaming.Sources(r.Context(), id, country)
	if err != nil {
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "sources failed"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"sources": sources, "country": country})
}

func (s *Server) handleLibraryEnrich(w http.ResponseWriter, r *http.Request) {
	_, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	titleID := r.URL.Query().Get("title_id")
	titleType := r.URL.Query().Get("title_type")
	if titleID == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "title_id required"})
		return
	}
	if s.jobs != nil {
		_ = s.jobs.EnqueueEnrich(r.Context(), titleID, titleType)
	}
	writeJSON(w, http.StatusAccepted, map[string]any{"ok": true, "queued": true})
}
