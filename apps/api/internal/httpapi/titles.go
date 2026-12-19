package httpapi

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"strings"
	"time"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/streaming"
)

const availabilityCacheTTL = 24 * time.Hour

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
	poster := normalizePosterURL(firstNonEmptyString(
		raw["poster"],
		raw["posterLarge"],
		raw["posterMedium"],
		raw["poster_url"],
		raw["posterUrl"],
		raw["image_url"],
		raw["image"],
		raw["backdrop"],
	))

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
		// Already-normalized UnifiedTitle payloads from cache / SA.
		if existing, ok := raw["sources"].([]map[string]any); ok && len(existing) > 0 {
			sources = existing
		}
	}
	if sources != nil {
		out["sources"] = sources
		if as := firstNonEmptyString(raw["availabilitySource"]); as != "" {
			out["availabilitySource"] = as
		} else {
			out["availabilitySource"] = "watchmode"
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
	res, err := s.streaming.SearchWithMeta(r.Context(), q, r.URL.Query().Get("type"), country)
	if err != nil {
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "search failed"})
		return
	}
	out := make([]map[string]any, 0, len(res.Titles))
	for _, t := range res.Titles {
		out = append(out, toUnifiedTitle(t))
	}
	payload := map[string]any{"titles": out, "totalCount": len(out)}
	if res.Provider != "" && res.Provider != "watchmode_autocomplete" && res.Provider != "watchmode_search" {
		payload["searchProvider"] = res.Provider
	}
	if res.WatchmodeQuota && res.Provider != "watchmode_autocomplete" && res.Provider != "watchmode_search" {
		payload["watchmodeQuotaExceeded"] = true
	}
	writeJSON(w, http.StatusOK, payload)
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
	country := r.URL.Query().Get("country")
	if country == "" {
		_ = s.pool.QueryRow(r.Context(), `SELECT COALESCE(country_code, 'MX') FROM profiles WHERE id=$1`, userID).Scan(&country)
	}
	if country == "" {
		country = "MX"
	}

	details, err := s.streaming.TitleWithAvailability(r.Context(), id, country)
	if err != nil || details == nil {
		// Provider outage/quota: serve hydrated cache; try SA sources from name/imdb hints.
		var fallback map[string]any
		if cached := s.readAvailabilityCache(r.Context(), []string{id}, country); len(cached) > 0 {
			fallback = cached[id]
		}
		if fallback == nil {
			fallback = s.readAvailabilityCacheStale(r.Context(), id, country)
		}
		if fallback != nil {
			filled := s.streaming.AttachSAAvailability(r.Context(), id, country, fallback)
			normalized := normalizeDetails(filled, id)
			if streaming.HasSources(normalized) {
				s.writeAvailabilityCache(r.Context(), country, normalized)
			}
			writeJSON(w, http.StatusOK, normalized)
			return
		}
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "details failed"})
		return
	}
	normalized := normalizeDetails(details, id)
	s.writeAvailabilityCache(r.Context(), country, normalized)
	writeJSON(w, http.StatusOK, normalized)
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
	details, err := s.streaming.TitleWithAvailability(r.Context(), id, country)
	if err != nil || details == nil {
		writeJSON(w, http.StatusBadGateway, map[string]string{"error": "sources failed"})
		return
	}
	normalized := normalizeDetails(details, id)
	sources, _ := normalized["sources"].([]map[string]any)
	if sources == nil {
		if raw, ok := normalized["sources"].([]any); ok {
			sources = make([]map[string]any, 0, len(raw))
			for _, item := range raw {
				if m, ok := item.(map[string]any); ok {
					sources = append(sources, m)
				}
			}
		}
	}
	writeJSON(w, http.StatusOK, map[string]any{"sources": sources, "country": country})
}

func isHydratedTitle(title map[string]any) bool {
	name, _ := title["name"].(string)
	poster, _ := title["poster"].(string)
	poster = normalizePosterURL(poster)
	return strings.TrimSpace(name) != "" || strings.HasPrefix(poster, "http")
}

func normalizePosterURL(raw string) string {
	s := strings.TrimSpace(raw)
	if s == "" {
		return ""
	}
	if strings.HasPrefix(s, "//") {
		return "https:" + s
	}
	return s
}

func (s *Server) readAvailabilityCache(ctx context.Context, ids []string, country string) map[string]map[string]any {
	out := map[string]map[string]any{}
	if s.pool == nil || len(ids) == 0 {
		return out
	}
	rows, err := s.pool.Query(ctx, `
		SELECT title_id, payload
		FROM title_availability_cache
		WHERE country_code = $1
		  AND title_id = ANY($2)
		  AND refreshed_at > now() - make_interval(secs => $3)
	`, country, ids, int(availabilityCacheTTL.Seconds()))
	if err != nil {
		return out
	}
	defer rows.Close()
	for rows.Next() {
		var titleID string
		var raw []byte
		if err := rows.Scan(&titleID, &raw); err != nil {
			continue
		}
		var payload map[string]any
		if err := json.Unmarshal(raw, &payload); err != nil || payload == nil {
			continue
		}
		normalized := normalizeDetails(payload, titleID)
		if !isHydratedTitle(normalized) {
			continue
		}
		out[titleID] = normalized
	}
	return out
}

// readAvailabilityCacheStale returns any cached payload for the title (ignores TTL).
// Used when the streaming provider is down so detail/Watch now still render.
func (s *Server) readAvailabilityCacheStale(ctx context.Context, id, country string) map[string]any {
	if s.pool == nil || id == "" {
		return nil
	}
	var raw []byte
	err := s.pool.QueryRow(ctx, `
		SELECT payload
		FROM title_availability_cache
		WHERE title_id = $1 AND country_code = $2
		ORDER BY refreshed_at DESC
		LIMIT 1
	`, id, country).Scan(&raw)
	if err != nil || len(raw) == 0 {
		// Fall back to any country for this title id.
		err = s.pool.QueryRow(ctx, `
			SELECT payload
			FROM title_availability_cache
			WHERE title_id = $1
			ORDER BY refreshed_at DESC
			LIMIT 1
		`, id).Scan(&raw)
		if err != nil || len(raw) == 0 {
			return nil
		}
	}
	var payload map[string]any
	if err := json.Unmarshal(raw, &payload); err != nil || payload == nil {
		return nil
	}
	normalized := normalizeDetails(payload, id)
	if !isHydratedTitle(normalized) {
		return nil
	}
	return normalized
}

func (s *Server) writeAvailabilityCache(ctx context.Context, country string, title map[string]any) {
	if s.pool == nil || title == nil {
		return
	}
	id := asString(title["id"])
	if id == "" || !isHydratedTitle(title) {
		return
	}
	payload, err := json.Marshal(title)
	if err != nil {
		return
	}
	_, _ = s.pool.Exec(ctx, `
		INSERT INTO title_availability_cache (title_id, country_code, payload, refreshed_at)
		VALUES ($1, $2, $3::jsonb, now())
		ON CONFLICT (title_id, country_code) DO UPDATE
		SET payload = EXCLUDED.payload, refreshed_at = now()
	`, id, country, string(payload))
}

func (s *Server) fetchAndNormalizeTitle(ctx context.Context, id, country string) (map[string]any, error) {
	details, err := s.streaming.TitleWithAvailability(ctx, id, country)
	if err != nil {
		return nil, err
	}
	normalized := normalizeDetails(details, id)
	if !isHydratedTitle(normalized) {
		return nil, fmt.Errorf("empty title %s", id)
	}
	return normalized, nil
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
		// mode=fast: return cache hits as-is (posters/names) without SA/provider round-trips.
		Mode string `json:"mode"`
	}
	_ = json.NewDecoder(r.Body).Decode(&body)
	country := strings.ToUpper(strings.TrimSpace(body.Country))
	if country == "" {
		country = "MX"
	}
	fast := strings.EqualFold(strings.TrimSpace(body.Mode), "fast")

	if len(body.IDs) > 0 {
		limit := 24
		if fast {
			limit = 48
		}
		if len(body.IDs) > limit {
			body.IDs = body.IDs[:limit]
		}
		ids := make([]string, 0, len(body.IDs))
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
			ids = append(ids, id)
		}

		cached := s.readAvailabilityCache(r.Context(), ids, country)
		if fast {
			// Also accept stale cache for first paint.
			anyCache := s.readAvailabilityCacheAny(r.Context(), ids, country)
			for id, hit := range anyCache {
				if _, ok := cached[id]; !ok {
					cached[id] = hit
				}
			}
		}
		titles := make([]map[string]any, 0, len(ids))
		for _, id := range ids {
			if hit, ok := cached[id]; ok {
				if fast || streaming.HasSources(hit) {
					titles = append(titles, hit)
					continue
				}
				// Metadata-only cache (common after Watchmode quota): still fill MX sources via SA.
				filled := s.streaming.AttachSAAvailability(r.Context(), id, country, hit)
				normalized := normalizeDetails(filled, id)
				if streaming.HasSources(normalized) {
					s.writeAvailabilityCache(r.Context(), country, normalized)
				}
				titles = append(titles, normalized)
				continue
			}
			if fast {
				// Skip slow provider calls; caller can re-enrich without mode=fast.
				continue
			}
			normalized, err := s.fetchAndNormalizeTitle(r.Context(), id, country)
			if err != nil {
				if stale := s.readAvailabilityCacheStale(r.Context(), id, country); stale != nil {
					filled := s.streaming.AttachSAAvailability(r.Context(), id, country, stale)
					normalized = normalizeDetails(filled, id)
					if streaming.HasSources(normalized) {
						s.writeAvailabilityCache(r.Context(), country, normalized)
					}
					titles = append(titles, normalized)
				}
				continue
			}
			s.writeAvailabilityCache(r.Context(), country, normalized)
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
