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
		if saID := saShowIDFromWatchmodeDetails(details); saID != "" {
			if sa := c.saGetShow(ctx, saID, country, appTitleID); sa != nil {
				// Prefer Watchmode metadata when SA omits fields.
				if name, _ := details["title"].(string); name != "" {
					if cur, _ := sa["name"].(string); cur == "" {
						sa["name"] = name
					}
				}
				if poster := firstString(details, "poster", "posterLarge", "poster_url"); poster != "" {
					if cur, _ := sa["poster"].(string); cur == "" {
						sa["poster"] = poster
					}
				}
				return sa, nil
			}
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
