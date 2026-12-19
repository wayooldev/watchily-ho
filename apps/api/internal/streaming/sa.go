package streaming

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"net/url"
	"strings"
)

const rapidAPIHost = "streaming-availability.p.rapidapi.com"

func (c *Client) saSearch(ctx context.Context, q, typ, country string) []Title {
	if country == "" {
		country = "MX"
	}
	country = strings.ToLower(country)
	if c.motnKey != "" {
		if titles := c.saSearchDirect(ctx, q, typ, country); len(titles) > 0 {
			return titles
		}
	}
	if c.saRapidKey != "" {
		return c.saSearchRapidAPI(ctx, q, typ, country)
	}
	return nil
}

func (c *Client) saSearchDirect(ctx context.Context, q, typ, country string) []Title {
	u, _ := url.Parse("https://api.movieofthenight.com/v4/shows/search/title")
	qs := u.Query()
	qs.Set("title", q)
	qs.Set("country", country)
	qs.Set("output_language", "es")
	u.RawQuery = qs.Encode()
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u.String(), nil)
	if err != nil {
		return nil
	}
	req.Header.Set("X-API-Key", c.motnKey)
	return c.decodeSASearch(ctx, req, typ)
}

func (c *Client) saSearchRapidAPI(ctx context.Context, q, typ, country string) []Title {
	u, _ := url.Parse(fmt.Sprintf("https://%s/shows/search/title", rapidAPIHost))
	qs := u.Query()
	qs.Set("title", q)
	qs.Set("country", country)
	qs.Set("output_language", "es")
	u.RawQuery = qs.Encode()
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u.String(), nil)
	if err != nil {
		return nil
	}
	req.Header.Set("X-RapidAPI-Key", c.saRapidKey)
	req.Header.Set("X-RapidAPI-Host", rapidAPIHost)
	return c.decodeSASearch(ctx, req, typ)
}

type saService struct {
	ID   string `json:"id"`
	Name string `json:"name"`
}

type saPrice struct {
	Amount   any    `json:"amount"`
	Currency string `json:"currency"`
}

type saOption struct {
	Type    string     `json:"type"`
	Link    string     `json:"link"`
	Quality string     `json:"quality"`
	Service *saService `json:"service"`
	Price   *saPrice   `json:"price"`
}

type saShow struct {
	ID                string                  `json:"id"`
	ImdbID            string                  `json:"imdbId"`
	TmdbID            any                     `json:"tmdbId"`
	Title             string                  `json:"title"`
	ShowType          string                  `json:"showType"`
	Type              string                  `json:"type"`
	Year              int                     `json:"year"`
	ReleaseYear       int                     `json:"releaseYear"`
	Overview          string                  `json:"overview"`
	PosterURLs        map[string]any          `json:"posterURLs"`
	ImageSet          map[string]any          `json:"imageSet"`
	StreamingOptions  map[string][]saOption   `json:"streamingOptions"`
}

func (c *Client) decodeSASearch(ctx context.Context, req *http.Request, typ string) []Title {
	res, err := c.http.Do(req)
	if err != nil {
		return nil
	}
	defer res.Body.Close()
	if res.StatusCode >= 300 {
		return nil
	}
	var payload json.RawMessage
	if err := json.NewDecoder(res.Body).Decode(&payload); err != nil {
		return nil
	}
	shows, err := parseSAShowList(payload)
	if err != nil || len(shows) == 0 {
		return nil
	}
	out := make([]Title, 0, min(len(shows), 20))
	for i, show := range shows {
		if i >= 20 {
			break
		}
		title := mapSAShowToTitle(show, i)
		if typ != "" && title.Type != mapSAFilterType(typ) {
			continue
		}
		out = append(out, title)
	}
	if typ != "" && len(out) == 0 {
		// SA might not have typed matches; return unfiltered slice when filters remove all.
		for i, show := range shows {
			if i >= 20 {
				break
			}
			out = append(out, mapSAShowToTitle(show, i))
		}
	}
	return out
}

func parseSAShowList(raw json.RawMessage) ([]saShow, error) {
	var arr []saShow
	if err := json.Unmarshal(raw, &arr); err == nil {
		return arr, nil
	}
	var wrapped struct {
		Result []saShow `json:"result"`
	}
	if err := json.Unmarshal(raw, &wrapped); err != nil {
		return nil, err
	}
	return wrapped.Result, nil
}

func mapSAFilterType(typ string) string {
	switch typ {
	case "series", "tv", "tv_series":
		return "series"
	default:
		return "movie"
	}
}

func mapSAShowToTitle(show saShow, idx int) Title {
	id := strings.TrimSpace(show.ID)
	if id == "" && show.ImdbID != "" {
		id = show.ImdbID
	} else if id == "" && show.TmdbID != nil {
		id = fmt.Sprint(show.TmdbID)
	} else if id == "" {
		id = fmt.Sprintf("sa-%d", idx)
	}
	showType := show.ShowType
	if showType == "" {
		showType = show.Type
	}
	t := "movie"
	if showType == "series" || showType == "tv" || showType == "tv_series" {
		t = "series"
	}
	year := show.Year
	if year == 0 {
		year = show.ReleaseYear
	}
	var yearAny any
	if year != 0 {
		yearAny = year
	}
	return Title{
		ID:        id,
		Title:     show.Title,
		Type:      t,
		Year:      yearAny,
		PosterURL: saPosterURL(show),
		Overview:  show.Overview,
		ImdbID:    show.ImdbID,
		TmdbID:    show.TmdbID,
	}
}

func saPosterURL(show saShow) string {
	if show.PosterURLs != nil {
		for _, key := range []string{"original", "500", "300", "100"} {
			if s, ok := show.PosterURLs[key].(string); ok && strings.TrimSpace(s) != "" {
				return normalizePosterURL(s)
			}
		}
		for _, v := range show.PosterURLs {
			if s, ok := v.(string); ok && strings.TrimSpace(s) != "" {
				return normalizePosterURL(s)
			}
		}
	}
	if show.ImageSet != nil {
		for _, nestKey := range []string{"verticalPoster", "horizontalPoster", "verticalBackdrop", "horizontalBackdrop"} {
			if nested, ok := show.ImageSet[nestKey].(map[string]any); ok {
				for _, k := range []string{"w720", "w600", "w480", "w360", "w240"} {
					if s, ok := nested[k].(string); ok && strings.TrimSpace(s) != "" {
						return normalizePosterURL(s)
					}
				}
				for _, v := range nested {
					if s, ok := v.(string); ok && strings.TrimSpace(s) != "" {
						return normalizePosterURL(s)
					}
				}
			}
		}
		if s, ok := show.ImageSet["poster"].(string); ok && strings.TrimSpace(s) != "" {
			return normalizePosterURL(s)
		}
	}
	return ""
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

func min(a, b int) int {
	if a < b {
		return a
	}
	return b
}

// saGetShow loads SA metadata + country streaming options.
// appTitleID is preserved as the public UnifiedTitle.id (Watchmode id when hydrating from WM).
func (c *Client) saGetShow(ctx context.Context, showID, country, appTitleID string) map[string]any {
	if country == "" {
		country = "MX"
	}
	country = strings.ToLower(country)
	showID = strings.TrimSpace(showID)
	if showID == "" {
		return nil
	}
	if c.motnKey != "" {
		if show := c.saGetShowDirect(ctx, showID, country); show != nil {
			return mapSAShowToUnifiedMap(*show, appTitleID)
		}
	}
	if c.saRapidKey != "" {
		if show := c.saGetShowRapidAPI(ctx, showID, country); show != nil {
			return mapSAShowToUnifiedMap(*show, appTitleID)
		}
	}
	return nil
}

func (c *Client) saGetShowDirect(ctx context.Context, showID, country string) *saShow {
	u, _ := url.Parse(fmt.Sprintf("https://api.movieofthenight.com/v4/shows/%s", url.PathEscape(showID)))
	qs := u.Query()
	qs.Set("country", country)
	u.RawQuery = qs.Encode()
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u.String(), nil)
	if err != nil {
		return nil
	}
	req.Header.Set("X-API-Key", c.motnKey)
	return c.decodeSAShow(ctx, req)
}

func (c *Client) saGetShowRapidAPI(ctx context.Context, showID, country string) *saShow {
	u, _ := url.Parse(fmt.Sprintf("https://%s/shows/%s", rapidAPIHost, url.PathEscape(showID)))
	qs := u.Query()
	qs.Set("country", country)
	u.RawQuery = qs.Encode()
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u.String(), nil)
	if err != nil {
		return nil
	}
	req.Header.Set("X-RapidAPI-Key", c.saRapidKey)
	req.Header.Set("X-RapidAPI-Host", rapidAPIHost)
	return c.decodeSAShow(ctx, req)
}

func (c *Client) decodeSAShow(ctx context.Context, req *http.Request) *saShow {
	res, err := c.http.Do(req)
	if err != nil {
		return nil
	}
	defer res.Body.Close()
	if res.StatusCode >= 300 {
		return nil
	}
	var payload json.RawMessage
	if err := json.NewDecoder(res.Body).Decode(&payload); err != nil {
		return nil
	}
	var show saShow
	if err := json.Unmarshal(payload, &show); err == nil && (show.Title != "" || show.ID != "") {
		return &show
	}
	var wrapped struct {
		Result *saShow `json:"result"`
	}
	if err := json.Unmarshal(payload, &wrapped); err != nil || wrapped.Result == nil {
		return nil
	}
	return wrapped.Result
}

func mapSAOptionType(t string) string {
	switch strings.ToLower(t) {
	case "subscription", "sub":
		return "sub"
	case "rent":
		return "rent"
	case "buy":
		return "buy"
	default:
		return "free"
	}
}

func mapSAShowToUnifiedMap(show saShow, appTitleID string) map[string]any {
	id := strings.TrimSpace(appTitleID)
	if id == "" {
		id = strings.TrimSpace(show.ID)
	}
	if id == "" && show.ImdbID != "" {
		id = show.ImdbID
	}
	title := mapSAShowToTitle(show, 0)
	sources := make([]any, 0)
	if show.StreamingOptions != nil {
		for _, opts := range show.StreamingOptions {
			for _, opt := range opts {
				providerID := "unknown"
				providerName := "unknown"
				if opt.Service != nil {
					if opt.Service.ID != "" {
						providerID = opt.Service.ID
					}
					if opt.Service.Name != "" {
						providerName = opt.Service.Name
					} else {
						providerName = providerID
					}
				}
				src := map[string]any{
					"providerId":   providerID,
					"providerName": providerName,
					"type":         mapSAOptionType(opt.Type),
					"url":          opt.Link,
				}
				if opt.Quality != "" {
					src["quality"] = strings.ToUpper(opt.Quality)
				}
				if opt.Price != nil {
					switch v := opt.Price.Amount.(type) {
					case float64:
						src["price"] = v
					case string:
						src["price"] = v
					}
					if opt.Price.Currency != "" {
						src["currency"] = opt.Price.Currency
					}
				}
				sources = append(sources, src)
			}
		}
	}
	out := map[string]any{
		"id":                 id,
		"name":               title.Title,
		"title":              title.Title,
		"type":               title.Type,
		"overview":           title.Overview,
		"availabilitySource": "sa",
	}
	if title.Year != nil {
		out["year"] = title.Year
	}
	if title.PosterURL != "" {
		out["poster"] = title.PosterURL
	}
	if title.ImdbID != "" {
		out["imdb_id"] = title.ImdbID
		out["imdbId"] = title.ImdbID
	}
	if title.TmdbID != nil {
		out["tmdb_id"] = title.TmdbID
		out["tmdbId"] = title.TmdbID
	}
	if len(sources) > 0 {
		out["sources"] = sources
	}
	return out
}