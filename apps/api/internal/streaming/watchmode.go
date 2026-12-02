package streaming

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"net/url"
	"os"
	"time"
)

type Title struct {
	ID          string `json:"id"`
	Title       string `json:"title"`
	Type        string `json:"type"`
	Year        any    `json:"year,omitempty"`
	PosterURL   string `json:"posterUrl,omitempty"`
	Overview    string `json:"overview,omitempty"`
	ImdbID      string `json:"imdbId,omitempty"`
	TmdbID      any    `json:"tmdbId,omitempty"`
}

type Client struct {
	watchmodeKey string
	motnKey      string
	saRapidKey   string
	http         *http.Client
}

func NewClientFromEnv() *Client {
	sa := os.Getenv("STREAMING_AVAILABILITY_API_KEY")
	if sa == "" {
		sa = os.Getenv("RAPIDAPI_KEY")
	}
	return &Client{
		watchmodeKey: os.Getenv("WATCHMODE_API_KEY"),
		motnKey:      os.Getenv("MOVIEOFTHENIGHT_API_KEY"),
		saRapidKey:   sa,
		http:         &http.Client{Timeout: 12 * time.Second},
	}
}

func watchmodeTypesParam(typ string) string {
	switch typ {
	case "series", "tv", "tv_series":
		return "tv_series"
	case "movie":
		return "movie"
	case "":
		return ""
	default:
		return typ
	}
}

func mapWatchmodeType(wmType string) string {
	if wmType == "tv_series" || wmType == "tv_miniseries" {
		return "series"
	}
	return "movie"
}

func filterTitlesByType(titles []Title, typ string) []Title {
	if typ == "" {
		return titles
	}
	want := mapWatchmodeType(watchmodeTypesParam(typ))
	out := make([]Title, 0, len(titles))
	for _, t := range titles {
		if t.Type == want {
			out = append(out, t)
		}
	}
	return out
}

func watchmodeQuotaStatus(code int) bool {
	return code == http.StatusTooManyRequests || code == 402 || code == 403
}

func (c *Client) watchmodeAutocomplete(ctx context.Context, q, typ string) ([]Title, bool) {
	if c.watchmodeKey == "" {
		return nil, false
	}
	u, _ := url.Parse("https://api.watchmode.com/v1/autocomplete-search/")
	qs := u.Query()
	qs.Set("apiKey", c.watchmodeKey)
	qs.Set("search_value", q)
	qs.Set("search_type", "2")
	if types := watchmodeTypesParam(typ); types != "" {
		qs.Set("types", types)
	}
	u.RawQuery = qs.Encode()
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u.String(), nil)
	if err != nil {
		return nil, false
	}
	res, err := c.http.Do(req)
	if err != nil {
		return nil, false
	}
	defer res.Body.Close()
	if res.StatusCode >= 300 {
		return nil, watchmodeQuotaStatus(res.StatusCode)
	}
	var raw struct {
		Results []struct {
			ID       int    `json:"id"`
			Name     string `json:"name"`
			Type     string `json:"type"`
			Year     any    `json:"year"`
			ImageURL string `json:"image_url"`
			ImdbID   string `json:"imdb_id"`
			TmdbID   any    `json:"tmdb_id"`
		} `json:"results"`
	}
	if err := json.NewDecoder(res.Body).Decode(&raw); err != nil {
		return nil, false
	}
	out := make([]Title, 0, len(raw.Results))
	for _, r := range raw.Results {
		out = append(out, Title{
			ID:        fmt.Sprintf("%d", r.ID),
			Title:     r.Name,
			Type:      mapWatchmodeType(r.Type),
			Year:      r.Year,
			PosterURL: r.ImageURL,
			ImdbID:    r.ImdbID,
			TmdbID:    r.TmdbID,
		})
	}
	return filterTitlesByType(out, typ), false
}

func (c *Client) watchmodeTitleSearch(ctx context.Context, q, typ string) ([]Title, bool) {
	if c.watchmodeKey == "" {
		return nil, false
	}
	u, _ := url.Parse("https://api.watchmode.com/v1/search/")
	qs := u.Query()
	qs.Set("apiKey", c.watchmodeKey)
	qs.Set("search_field", "name")
	qs.Set("search_value", q)
	if types := watchmodeTypesParam(typ); types != "" {
		qs.Set("types", types)
	}
	u.RawQuery = qs.Encode()
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u.String(), nil)
	if err != nil {
		return nil, false
	}
	res, err := c.http.Do(req)
	if err != nil {
		return nil, false
	}
	defer res.Body.Close()
	if res.StatusCode >= 300 {
		return nil, watchmodeQuotaStatus(res.StatusCode)
	}
	var raw struct {
		TitleResults []struct {
			ID     int    `json:"id"`
			Name   string `json:"name"`
			Type   string `json:"type"`
			Year   any    `json:"year"`
			Image  string `json:"image"`
			ImdbID string `json:"imdb_id"`
			TmdbID any    `json:"tmdb_id"`
		} `json:"title_results"`
	}
	if err := json.NewDecoder(res.Body).Decode(&raw); err != nil {
		return nil, false
	}
	out := make([]Title, 0, len(raw.TitleResults))
	for _, r := range raw.TitleResults {
		out = append(out, Title{
			ID:        fmt.Sprintf("%d", r.ID),
			Title:     r.Name,
			Type:      mapWatchmodeType(r.Type),
			Year:      r.Year,
			PosterURL: r.Image,
			ImdbID:    r.ImdbID,
			TmdbID:    r.TmdbID,
		})
	}
	return filterTitlesByType(out, typ), false
}

func (c *Client) Details(ctx context.Context, titleID string) (map[string]any, error) {
	if c.watchmodeKey == "" {
		return map[string]any{"id": titleID}, nil
	}
	u := fmt.Sprintf("https://api.watchmode.com/v1/title/%s/details/?apiKey=%s", url.PathEscape(titleID), url.QueryEscape(c.watchmodeKey))
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u, nil)
	if err != nil {
		return nil, err
	}
	res, err := c.http.Do(req)
	if err != nil {
		return nil, err
	}
	defer res.Body.Close()
	if res.StatusCode >= 300 {
		return nil, fmt.Errorf("watchmode details status %d", res.StatusCode)
	}
	var raw map[string]any
	if err := json.NewDecoder(res.Body).Decode(&raw); err != nil {
		return nil, err
	}
	return raw, nil
}

func (c *Client) Sources(ctx context.Context, titleID, country string) ([]map[string]any, error) {
	if c.watchmodeKey == "" {
		return []map[string]any{}, nil
	}
	if country == "" {
		country = "MX"
	}
	u := fmt.Sprintf(
		"https://api.watchmode.com/v1/title/%s/sources/?apiKey=%s&regions=%s",
		url.PathEscape(titleID), url.QueryEscape(c.watchmodeKey), url.QueryEscape(country),
	)
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u, nil)
	if err != nil {
		return nil, err
	}
	res, err := c.http.Do(req)
	if err != nil {
		return nil, err
	}
	defer res.Body.Close()
	if res.StatusCode >= 300 {
		return nil, fmt.Errorf("watchmode sources status %d", res.StatusCode)
	}
	var raw []map[string]any
	if err := json.NewDecoder(res.Body).Decode(&raw); err != nil {
		return nil, err
	}
	return raw, nil
}
