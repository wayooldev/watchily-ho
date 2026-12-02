package httpapi

import (
	"encoding/json"
	"fmt"
	"net/http"
	"strings"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/streaming"
)

func toUnifiedTitle(t streaming.Title) map[string]any {
	return map[string]any{
		"id":     t.ID,
		"name":   t.Title,
		"type":   t.Type,
		"year":   t.Year,
		"poster": t.PosterURL,
	}
}

func normalizeDetails(raw map[string]any, fallbackID string) map[string]any {
	if raw == nil {
		return map[string]any{"id": fallbackID, "name": "", "type": "movie"}
	}
	out := map[string]any{}
	for k, v := range raw {
		out[k] = v
	}
	if _, ok := out["id"]; !ok {
		out["id"] = fallbackID
	}
	if name, ok := out["title"].(string); ok && out["name"] == nil {
		out["name"] = name
	}
	if name, ok := out["name"].(string); (!ok || name == "") && out["original_title"] != nil {
		out["name"] = fmt.Sprint(out["original_title"])
	}
	if typ, ok := out["type"].(string); ok {
		if typ == "tv_series" || typ == "tv_miniseries" {
			out["type"] = "series"
		} else if typ != "series" {
			out["type"] = "movie"
		}
	} else {
		out["type"] = "movie"
	}
	if poster, ok := out["poster"].(string); !ok || poster == "" {
		if p, ok := out["poster_url"].(string); ok {
			out["poster"] = p
		} else if p, ok := out["backdrop"].(string); ok {
			out["poster"] = p
		}
	}
	return out
}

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
	out := make([]map[string]any, 0, len(titles))
	for _, t := range titles {
		out = append(out, toUnifiedTitle(t))
	}
	writeJSON(w, http.StatusOK, map[string]any{"titles": out, "totalCount": len(out)})
}

func (s *Server) handleTitlesPopular(w http.ResponseWriter, r *http.Request) {
	_, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	titles, err := s.streaming.Search(r.Context(), "a", "", "MX")
	if err != nil {
		writeJSON(w, http.StatusOK, map[string]any{"titles": []any{}})
		return
	}
	if len(titles) > 24 {
		titles = titles[:24]
	}
	out := make([]map[string]any, 0, len(titles))
	for _, t := range titles {
		out = append(out, toUnifiedTitle(t))
	}
	writeJSON(w, http.StatusOK, map[string]any{"titles": out})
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
	writeJSON(w, http.StatusOK, normalizeDetails(details, id))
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

	var body struct {
		IDs     []string `json:"ids"`
		Country string   `json:"country"`
	}
	_ = json.NewDecoder(r.Body).Decode(&body)
	if len(body.IDs) > 0 {
		if len(body.IDs) > 24 {
			body.IDs = body.IDs[:24]
		}
		titles := make([]map[string]any, 0, len(body.IDs))
		seen := map[string]struct{}{}
		for _, id := range body.IDs {
			id = strings.TrimSpace(id)
			if id == "" {
				continue
			}
			if _, ok := seen[id]; ok {
				continue
			}
			seen[id] = struct{}{}
			details, err := s.streaming.Details(r.Context(), id)
			if err != nil {
				continue
			}
			titles = append(titles, normalizeDetails(details, id))
			if s.jobs != nil {
				_ = s.jobs.EnqueueEnrich(r.Context(), id, "")
			}
		}
		writeJSON(w, http.StatusOK, map[string]any{"titles": titles})
		return
	}

	titleID := r.URL.Query().Get("title_id")
	titleType := r.URL.Query().Get("title_type")
	if titleID == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "title_id or ids required"})
		return
	}
	if s.jobs != nil {
		_ = s.jobs.EnqueueEnrich(r.Context(), titleID, titleType)
	}
	writeJSON(w, http.StatusAccepted, map[string]any{"ok": true, "queued": true})
}
