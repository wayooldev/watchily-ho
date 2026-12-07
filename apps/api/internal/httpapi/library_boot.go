package httpapi

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

type bootListItem struct {
	ID        string `json:"id"`
	TitleID   string `json:"title_id"`
	TitleType string `json:"title_type"`
	Position  int    `json:"position"`
}

type bootListSection struct {
	ID        string         `json:"id"`
	Name      string         `json:"name"`
	Position  int            `json:"position"`
	ItemCount int            `json:"item_count"`
	Items     []bootListItem `json:"items"`
}

// GET /api/library/boot — one round-trip for My Library first paint.
// Returns lists+items, prefs, statuses, providers, country, and title metadata
// from Postgres title_availability_cache (no streaming provider calls).
func (s *Server) handleLibraryBoot(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}

	country := "MX"
	var (
		statusFilter, titleSort string
		countryCode             *string
	)
	_ = s.pool.QueryRow(r.Context(), `
		SELECT COALESCE(country_code, 'MX'), library_status_filter, library_title_sort
		FROM profiles WHERE id = $1
	`, userID).Scan(&countryCode, &statusFilter, &titleSort)
	if countryCode != nil && strings.TrimSpace(*countryCode) != "" {
		country = strings.ToUpper(strings.TrimSpace(*countryCode))
	}
	if statusFilter != "watching" && statusFilter != "finished" {
		statusFilter = "all"
	}
	if titleSort != "asc" && titleSort != "desc" {
		titleSort = "custom"
	}

	lists, titleIDs, err := s.loadBootLists(r.Context(), userID)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "lists"})
		return
	}

	statuses := map[string]string{}
	if rows, qerr := s.pool.Query(r.Context(), `
		SELECT title_id, status FROM user_title_statuses WHERE user_id = $1
	`, userID); qerr == nil {
		defer rows.Close()
		for rows.Next() {
			var id, st string
			if rows.Scan(&id, &st) == nil {
				statuses[id] = st
			}
		}
	}

	selectedProviders := make([]string, 0)
	if rows, qerr := s.pool.Query(r.Context(), `
		SELECT provider_id FROM user_providers WHERE user_id = $1
	`, userID); qerr == nil {
		defer rows.Close()
		for rows.Next() {
			var id string
			if rows.Scan(&id) == nil {
				selectedProviders = append(selectedProviders, id)
			}
		}
	}

	// Cache-only hydrate (ignore TTL) so posters paint without Watchmode/SA.
	titles := s.readAvailabilityCacheAny(r.Context(), titleIDs, country)

	writeJSON(w, http.StatusOK, map[string]any{
		"country": country,
		"prefs": map[string]string{
			"statusFilter": statusFilter,
			"titleSort":    titleSort,
		},
		"lists":             lists,
		"statuses":          statuses,
		"selectedProviders": selectedProviders,
		"titles":            titles,
	})
}

func (s *Server) loadBootLists(ctx context.Context, userID string) ([]bootListSection, []string, error) {
	rows, err := s.pool.Query(ctx, `
		SELECT l.id::text, l.name, l.position,
		       li.id::text, li.title_id, li.title_type, li.position
		FROM lists l
		LEFT JOIN list_items li ON li.list_id = l.id
		WHERE l.user_id = $1
		ORDER BY l.position ASC, li.position ASC NULLS LAST
	`, userID)
	if err != nil {
		return nil, nil, err
	}
	defer rows.Close()

	byID := map[string]*bootListSection{}
	order := make([]string, 0)
	titleIDs := make([]string, 0)
	seenTitle := map[string]struct{}{}

	for rows.Next() {
		var (
			listID, listName string
			listPos          int
			itemID, titleID  *string
			titleType        *string
			itemPos          *int
		)
		if err := rows.Scan(&listID, &listName, &listPos, &itemID, &titleID, &titleType, &itemPos); err != nil {
			return nil, nil, err
		}
		sec, ok := byID[listID]
		if !ok {
			sec = &bootListSection{
				ID:       listID,
				Name:     listName,
				Position: listPos,
				Items:    make([]bootListItem, 0),
			}
			byID[listID] = sec
			order = append(order, listID)
		}
		if itemID != nil && titleID != nil {
			tt := "movie"
			if titleType != nil && *titleType != "" {
				tt = *titleType
			}
			pos := 0
			if itemPos != nil {
				pos = *itemPos
			}
			sec.Items = append(sec.Items, bootListItem{
				ID:        *itemID,
				TitleID:   *titleID,
				TitleType: tt,
				Position:  pos,
			})
			sec.ItemCount++
			if _, seen := seenTitle[*titleID]; !seen {
				seenTitle[*titleID] = struct{}{}
				titleIDs = append(titleIDs, *titleID)
			}
		}
	}

	out := make([]bootListSection, 0, len(order))
	for _, id := range order {
		out = append(out, *byID[id])
	}
	return out, titleIDs, nil
}

// readAvailabilityCacheAny returns hydrated titles from cache for any age.
// Prefer exact country; fall back to newest payload for the title id.
func (s *Server) readAvailabilityCacheAny(ctx context.Context, ids []string, country string) map[string]map[string]any {
	out := map[string]map[string]any{}
	if s.pool == nil || len(ids) == 0 {
		return out
	}
	rows, err := s.pool.Query(ctx, `
		SELECT DISTINCT ON (title_id) title_id, payload
		FROM title_availability_cache
		WHERE title_id = ANY($1)
		ORDER BY title_id,
		         CASE WHEN country_code = $2 THEN 0 ELSE 1 END,
		         refreshed_at DESC
	`, ids, country)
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
