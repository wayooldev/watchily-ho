package streaming

import "context"

// SearchResult describes provider outcomes for title search.
type SearchResult struct {
	Titles         []Title
	Provider       string // watchmode_autocomplete | watchmode_search | streaming_availability | none
	WatchmodeQuota bool   // true when Watchmode returned 429 or similar quota errors
}

// Search tries Watchmode autocomplete, Watchmode text search, then Streaming Availability.
// Provider outages and quota errors never surface as errors to callers — only context cancellation can fail.
func (c *Client) Search(ctx context.Context, q, typ, country string) ([]Title, error) {
	res, err := c.SearchWithMeta(ctx, q, typ, country)
	if err != nil {
		return nil, err
	}
	return res.Titles, nil
}

func (c *Client) SearchWithMeta(ctx context.Context, q, typ, country string) (SearchResult, error) {
	if err := ctx.Err(); err != nil {
		return SearchResult{}, err
	}
	quota := false

	if titles, qHit := c.watchmodeAutocomplete(ctx, q, typ); len(titles) > 0 {
		return SearchResult{Titles: titles, Provider: "watchmode_autocomplete"}, nil
	} else if qHit {
		quota = true
	}

	if titles, qHit := c.watchmodeTitleSearch(ctx, q, typ); len(titles) > 0 {
		return SearchResult{Titles: titles, Provider: "watchmode_search"}, nil
	} else if qHit {
		quota = true
	}

	if titles := c.saSearch(ctx, q, typ, country); len(titles) > 0 {
		return SearchResult{Titles: titles, Provider: "streaming_availability"}, nil
	}

	return SearchResult{Titles: nil, Provider: "none", WatchmodeQuota: quota}, nil
}