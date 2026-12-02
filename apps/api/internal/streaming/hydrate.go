package streaming

import (
	"context"
	"fmt"
	"os"
	"strconv"
	"strings"
)

// Watchmode free/legacy plan_enabled regions (same as pre-cutover Next layer).
// MX and most LatAm are NOT enabled → availability must come from SA.
var watchmodeAvailabilityRegions = map[string]struct{}{
	"US": {}, "CA": {}, "GB": {}, "AU": {}, "BR": {}, "ES": {}, "IN": {},
}

func PreferSAAvailability(country string) bool {
	if strings.EqualFold(os.Getenv("AVAILABILITY_SA_FOR_UNSUPPORTED_REGIONS"), "0") ||
		strings.EqualFold(os.Getenv("AVAILABILITY_SA_FOR_UNSUPPORTED_REGIONS"), "false") {
		return false
	}
	_, ok := watchmodeAvailabilityRegions[strings.ToUpper(strings.TrimSpace(country))]
	return !ok
}

func LooksLikeExternalShowID(id string) bool {
	id = strings.TrimSpace(id)
	if id == "" {
		return false
	}
	if strings.HasPrefix(strings.ToLower(id), "tt") {
		return true
	}
	if strings.Contains(id, "/") {
		return true
	}
	// Pure numeric Watchmode ids are not SA show ids.
	if _, err := strconv.Atoi(id); err == nil {
		return false
	}
	return true
}

func saShowIDFromWatchmodeDetails(details map[string]any) string {
	if details == nil {
		return ""
	}
	imdb := strings.TrimSpace(fmt.Sprint(details["imdb_id"]))
	if imdb == "" {
		imdb = strings.TrimSpace(fmt.Sprint(details["imdbId"]))
	}
	if strings.HasPrefix(strings.ToLower(imdb), "tt") {
		return imdb
	}
	tmdb := details["tmdb_id"]
	if tmdb == nil {
		tmdb = details["tmdbId"]
	}
	if tmdb == nil {
		return ""
	}
	tmdbStr := strings.TrimSpace(fmt.Sprint(tmdb))
	if tmdbStr == "" || tmdbStr == "<nil>" {
		return ""
	}
	kind := "movie"
	tmdbType := strings.ToLower(fmt.Sprint(details["tmdb_type"]))
	wmType := strings.ToLower(fmt.Sprint(details["type"]))
	if tmdbType == "tv" || wmType == "tv_series" || wmType == "tv_miniseries" || wmType == "series" {
		kind = "tv"
	}
	return kind + "/" + tmdbStr
}

func HasSources(title map[string]any) bool {
	if title == nil {
		return false
	}
	switch v := title["sources"].(type) {
	case []any:
		return len(v) > 0
	case []map[string]any:
		return len(v) > 0
	default:
		return false
	}
}

func mergeSAOntoMeta(meta, sa map[string]any) map[string]any {
	if meta == nil {
		return sa
	}
	if sa == nil {
		return meta
	}
	out := map[string]any{}
	for k, v := range meta {
		out[k] = v
	}
	if sources, ok := sa["sources"]; ok {
		out["sources"] = sources
	}
	out["availabilitySource"] = "sa"
	if name, _ := out["name"].(string); strings.TrimSpace(name) == "" {
		if n, _ := sa["name"].(string); n != "" {
			out["name"] = n
		}
	}
	if poster, _ := out["poster"].(string); strings.TrimSpace(poster) == "" {
		if p, _ := sa["poster"].(string); p != "" {
			out["poster"] = p
		}
	}
	if overview, _ := out["overview"].(string); strings.TrimSpace(overview) == "" {
		if o, _ := sa["overview"].(string); o != "" {
			out["overview"] = o
		}
	}
	return out
}

// AttachSAAvailability fills sources via Streaming Availability using imdb/tmdb/name hints.
func (c *Client) AttachSAAvailability(ctx context.Context, appTitleID, country string, meta map[string]any) map[string]any {
	if country == "" {
		country = "MX"
	}
	if meta == nil {
		meta = map[string]any{"id": appTitleID}
	}
	if HasSources(meta) && fmt.Sprint(meta["availabilitySource"]) == "sa" {
		return meta
	}

	// Direct external ids.
	for _, key := range []string{"imdb_id", "imdbId"} {
		if id := strings.TrimSpace(fmt.Sprint(meta[key])); strings.HasPrefix(strings.ToLower(id), "tt") {
			if sa := c.saGetShow(ctx, id, country, appTitleID); sa != nil {
				return mergeSAOntoMeta(meta, sa)
			}
		}
	}
	if saID := saShowIDFromWatchmodeDetails(meta); saID != "" {
		if sa := c.saGetShow(ctx, saID, country, appTitleID); sa != nil {
			return mergeSAOntoMeta(meta, sa)
		}
	}
	if LooksLikeExternalShowID(appTitleID) {
		if sa := c.saGetShow(ctx, appTitleID, country, appTitleID); sa != nil {
			return mergeSAOntoMeta(meta, sa)
		}
	}

	name := firstString(meta, "name", "title", "original_title", "originalName")
	if name == "" {
		return meta
	}
	typ := firstString(meta, "type")
	if sa := c.saResolveByName(ctx, name, typ, country, appTitleID); sa != nil {
		return mergeSAOntoMeta(meta, sa)
	}
	return meta
}

func (c *Client) saResolveByName(ctx context.Context, name, typ, country, appTitleID string) map[string]any {
	titles := c.saSearch(ctx, name, typ, country)
	if len(titles) == 0 {
		return nil
	}
	best := titles[0]
	// Prefer exact case-insensitive title match when possible.
	want := strings.ToLower(strings.TrimSpace(name))
	for _, t := range titles {
		if strings.ToLower(strings.TrimSpace(t.Title)) == want {
			best = t
			break
		}
	}
	showID := best.ID
	if best.ImdbID != "" {
		showID = best.ImdbID
	}
	if show := c.saGetShow(ctx, showID, country, appTitleID); show != nil {
		return show
	}
	// Search hit alone (no second round-trip) — still useful if options were omitted.
	return mapSAShowToUnifiedMap(saShow{
		ID:       best.ID,
		ImdbID:   best.ImdbID,
		TmdbID:   best.TmdbID,
		Title:    best.Title,
		ShowType: best.Type,
		Overview: best.Overview,
		PosterURLs: map[string]any{
			"original": best.PosterURL,
		},
	}, appTitleID)
}

// TitleWithAvailability returns a raw details map (Watchmode-shaped or SA-shaped)
// including sources[] when possible. Keeps appTitleID as the public id.
func (c *Client) TitleWithAvailability(ctx context.Context, appTitleID, country string) (map[string]any, error) {
	if country == "" {
		country = "MX"
	}
	preferSA := PreferSAAvailability(country)

	// IDs from SA search (imdb / movie|tv / opaque) → SA first.
	if LooksLikeExternalShowID(appTitleID) {
		if sa := c.saGetShow(ctx, appTitleID, country, appTitleID); sa != nil {
			return sa, nil
		}
	}

	details, wmErr := c.Details(ctx, appTitleID)
	if wmErr != nil || details == nil {
		if sa := c.saGetShow(ctx, appTitleID, country, appTitleID); sa != nil {
			return sa, nil
		}
		if wmErr != nil {
			return nil, wmErr
		}
		return nil, fmt.Errorf("empty details")
	}

	if preferSA {
		filled := c.AttachSAAvailability(ctx, appTitleID, country, details)
		if HasSources(filled) {
			return filled, nil
		}
		details["sources"] = []any{}
		details["availabilitySource"] = "sa"
		return details, nil
	}

	if sources, err := c.Sources(ctx, appTitleID, country); err == nil && len(sources) > 0 {
		anySources := make([]any, 0, len(sources))
		for _, src := range sources {
			anySources = append(anySources, src)
		}
		details["sources"] = anySources
		details["availabilitySource"] = "watchmode"
	}
	return details, nil
}

func firstString(m map[string]any, keys ...string) string {
	for _, k := range keys {
		if s, ok := m[k].(string); ok && strings.TrimSpace(s) != "" {
			return s
		}
	}
	return ""
}
