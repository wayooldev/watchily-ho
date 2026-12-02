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
	apiKey string
	http   *http.Client
}

func NewClientFromEnv() *Client {
	return &Client{
		apiKey: os.Getenv("WATCHMODE_API_KEY"),
		http:   &http.Client{Timeout: 12 * time.Second},
	}
}

func (c *Client) Search(ctx context.Context, q, typ, country string) ([]Title, error) {
	if c.apiKey == "" {
		return []Title{}, nil
	}
	u, _ := url.Parse("https://api.watchmode.com/v1/autocomplete-search/")
	qs := u.Query()
	qs.Set("apiKey", c.apiKey)
	qs.Set("search_value", q)
	qs.Set("search_type", "2")
	if typ != "" {
		switch typ {
		case "series", "tv", "tv_series":
			qs.Set("types", "tv_series")
		case "movie":
			qs.Set("types", "movie")
		default:
			qs.Set("types", typ)
		}
	}
	u.RawQuery = qs.Encode()
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, u.String(), nil)
	if err != nil {
		return nil, err
	}
	res, err := c.http.Do(req)
	if err != nil {
		return nil, err
	}
	defer res.Body.Close()
	if res.StatusCode >= 300 {
		return nil, fmt.Errorf("watchmode search status %d", res.StatusCode)
	}
	var raw struct {
		Results []struct {
			ID         int    `json:"id"`
			Name       string `json:"name"`
			Type       string `json:"type"`
			Year       any    `json:"year"`
			ImageURL   string `json:"image_url"`
			ImdbID     string `json:"imdb_id"`
			TmdbID     any    `json:"tmdb_id"`
		} `json:"results"`
	}
	if err := json.NewDecoder(res.Body).Decode(&raw); err != nil {
		return nil, err
	}
	out := make([]Title, 0, len(raw.Results))
	for _, r := range raw.Results {
		t := "movie"
		if r.Type == "tv_series" || r.Type == "tv_miniseries" {
			t = "series"
		}
		out = append(out, Title{
			ID:        fmt.Sprintf("%d", r.ID),
			Title:     r.Name,
			Type:      t,
			Year:      r.Year,
			PosterURL: r.ImageURL,
			ImdbID:    r.ImdbID,
			TmdbID:    r.TmdbID,
		})
	}
	_ = country
	return out, nil
}

func (c *Client) Details(ctx context.Context, titleID string) (map[string]any, error) {
	if c.apiKey == "" {
		return map[string]any{"id": titleID}, nil
	}
	u := fmt.Sprintf("https://api.watchmode.com/v1/title/%s/details/?apiKey=%s", url.PathEscape(titleID), url.QueryEscape(c.apiKey))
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
	if c.apiKey == "" {
		return []map[string]any{}, nil
	}
	if country == "" {
		country = "MX"
	}
	u := fmt.Sprintf(
		"https://api.watchmode.com/v1/title/%s/sources/?apiKey=%s&regions=%s",
		url.PathEscape(titleID), url.QueryEscape(c.apiKey), url.QueryEscape(country),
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
