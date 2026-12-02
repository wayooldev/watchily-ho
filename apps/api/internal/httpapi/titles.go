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

func asString(v any) string {
	switch t := v.(type) {
	case string:
		return t
	case float64:
		if t == float64(int64(t)) {
			return fmt.Sprintf("%d", int64(t))
		}
		return fmt.Sprint(t)
	case json.Number:
		return t.String()
	case nil:
		return ""
	default:
		return fmt.Sprint(t)
	}
}

func firstNonEmptyString(values ...any) string {
	for _, v := range values {
		s := strings.TrimSpace(asString(v))
		if s != "" {
			return s
		}
	}
	return ""
}

func normalizeTitleType(raw any) string {
	typ := strings.ToLower(asString(raw))
	switch typ {
	case "series", "tv_series", "tv_miniseries", "tv":
		return "series"
	default:
		if typ == "" {
			return "movie"
		}
		return "movie"
	}
}

func mapWatchmodeSources(raw any) []map[string]any {
	arr, ok := raw.([]any)
	if !ok || len(arr) == 0 {
		return nil
	}
	out := make([]map[string]any, 0, len(arr))
	for _, item := range arr {
		src, ok := item.(map[string]any)
		if !ok {
			continue
		}
		name := firstNonEmptyString(src["name"], src["providerName"])
		url := firstNonEmptyString(src["web_url"], src["url"])
		typ := strings.ToLower(firstNonEmptyString(src["type"]))
		if typ == "" {
			typ = "sub"
		}
		providerID := firstNonEmptyString(src["source_id"], src["providerId"], src["id"])
		mapped := map[string]any{
			"providerId":   providerID,
			"providerName": name,
			"type":         typ,
			"url":          url,
		}
		if price, ok := src["price"]; ok {
			mapped["price"] = price
		}
		if currency := asString(src["currency"]); currency != "" {
			mapped["currency"] = currency
		}
		if format := asString(src["format"]); format != "" {
			mapped["quality"] = format
		}
		out = append(out, mapped)
	}
	if len(out) == 0 {
		return nil
	}
	return out
}

// normalizeDetails maps Watchmode (or cache) payloads into the UnifiedTitle shape
// expected by the Vite client (string id, name, poster, sources[]).
func normalizeDetails(raw map[string]any, fallbackID string) map[string]any {
	if raw == nil {
		return map[string]any{
			"id":   fallbackID,
			"name": "",
			"type": "movie",
		}
	}

	id := firstNonEmptyString(raw["id"], fallbackID)
	if id == "" {
		id = fallbackID
	}

	name := firstNonEmptyString(raw["name"], raw["title"], raw["original_title"], raw["originalName"])
	poster := firstNonEmptyString(
		raw["poster"],
		raw["posterLarge"],
		raw["posterMedium"],
		raw["poster_url"],
		raw["posterUrl"],
		raw["image_url"],
		raw["image"],
		raw["backdrop"],
	)

	out := map[string]any{
		"id":   id,
		"name": name,
		"type": normalizeTitleType(raw["type"]),
	}
	if poster != "" {
		out["poster"] = poster
	}
	if backdrop := firstNonEmptyString(raw["backdrop"]); backdrop != "" {
		out["backdrop"] = backdrop
	}
	if overview := firstNonEmptyString(raw["overview"], raw["plot_overview"]); overview != "" {
		out["overview"] = overview
	}
	if year, ok := raw["year"]; ok && year != nil {
		out["year"] = year
	}
	if v, ok := raw["imdb_rating"]; ok {
		out["imdbRating"] = v
	} else if v, ok := raw["imdbRating"]; ok {
		out["imdbRating"] = v
	}
	if v, ok := raw["rotten_tomatoes"]; ok {
		out["rottenTomatoesRating"] = v
	} else if v, ok := raw["rottenTomatoesRating"]; ok {
		out["rottenTomatoesRating"] = v
	}
	if v, ok := raw["user_rating"]; ok {
		out["userRating"] = v
	}
	if v, ok := raw["critic_score"]; ok {
		out["criticScore"] = v
	}
	if v, ok := raw["runtime_minutes"]; ok {
		out["runtime"] = v
	} else if v, ok := raw["runtime"]; ok {
		out["runtime"] = v
	}
	if genres, ok := raw["genre_names"]; ok {
		out["genres"] = genres
	} else if genres, ok := raw["genres"]; ok {
		out["genres"] = genres
	}
	if trailer := firstNonEmptyString(raw["trailer"]); trailer != "" {
		out["trailer"] = trailer
	}

	sources := mapWatchmodeSources(raw["sources"])
	if sources == nil {
		// Already-normalized UnifiedTitle payloads from cache.
		if existing, ok := raw["sources"].([]map[string]any); ok && len(existing) > 0 {
			sources = existing
		}
	}
	if sources != nil {
		out["sources"] = sources
		out["availabilitySource"] = "watchmode"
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
	out := make([]map[string]any, 0, len(titles))
	for _, t := range titles {
		out = append(out, toUnifiedTitle(t))
	}
	writeJSON(w, http.StatusOK, map[string]any{"titles": out})
}

func (s *Server) handleTitleGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	id := r.PathValue("id")
	if id == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "id required"})
		return
	}
	details, err := s.streaming.Details(r.Context(), id)
	if err != nil {
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "details failed"})
		return
	}
	country := r.URL.Query().Get("country")
	if country == "" {
		_ = s.pool.QueryRow(r.Context(), `SELECT COALESCE(country_code, 'MX') FROM profiles WHERE id=$1`, userID).Scan(&country)
	}
	if country == "" {
		country = "MX"
	}
	if sources, err := s.streaming.Sources(r.Context(), id, country); err == nil && len(sources) > 0 {
		anySources := make([]any, 0, len(sources))
		for _, src := range sources {
			anySources = append(anySources, src)
		}
		details["sources"] = anySources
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
	country := strings.ToUpper(strings.TrimSpace(body.Country))
	if country == "" {
		country = "MX"
	}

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
			if sources, err := s.streaming.Sources(r.Context(), id, country); err == nil && len(sources) > 0 {
				anySources := make([]any, 0, len(sources))
				for _, src := range sources {
					anySources = append(anySources, src)
				}
				details["sources"] = anySources
			}
			normalized := normalizeDetails(details, id)
			// Skip empty stubs that would leave the tile pending forever.
			name, _ := normalized["name"].(string)
			poster, _ := normalized["poster"].(string)
			if strings.TrimSpace(name) == "" && !strings.HasPrefix(poster, "http") {
				continue
			}
			titles = append(titles, normalized)
			if s.jobs != nil {
				_ = s.jobs.EnqueueEnrich(r.Context(), id, country)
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
