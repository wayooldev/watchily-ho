package streaming

import (
	"encoding/json"
	"testing"
)

func TestParseSAShowList_Array(t *testing.T) {
	raw := json.RawMessage(`[{"id":"1","title":"Spider-Man","showType":"movie","year":2002}]`)
	shows, err := parseSAShowList(raw)
	if err != nil {
		t.Fatal(err)
	}
	if len(shows) != 1 || shows[0].Title != "Spider-Man" {
		t.Fatalf("unexpected: %+v", shows)
	}
}

func TestParseSAShowList_Wrapped(t *testing.T) {
	raw := json.RawMessage(`{"result":[{"id":"2","title":"Spider-Man 2","showType":"movie"}]}`)
	shows, err := parseSAShowList(raw)
	if err != nil {
		t.Fatal(err)
	}
	if len(shows) != 1 || shows[0].ID != "2" {
		t.Fatalf("unexpected: %+v", shows)
	}
}

func TestMapSAShowToTitle(t *testing.T) {
	title := mapSAShowToTitle(saShow{
		ID:       "260",
		ImdbID:   "tt0145487",
		Title:    "Spider-Man",
		ShowType: "movie",
		Year:     2002,
		PosterURLs: map[string]any{
			"original": "https://example.com/poster.jpg",
		},
	}, 0)
	if title.ID != "260" || title.Type != "movie" || title.PosterURL == "" {
		t.Fatalf("unexpected: %+v", title)
	}
}

func TestSaPosterURL_ImageSetAndProtocolRelative(t *testing.T) {
	got := saPosterURL(saShow{
		ImageSet: map[string]any{
			"verticalPoster": map[string]any{
				"w240": "//cdn.example.com/p.jpg",
			},
		},
	})
	if got != "https://cdn.example.com/p.jpg" {
		t.Fatalf("expected normalized https poster, got %q", got)
	}
}

func TestFilterTitlesByType(t *testing.T) {
	in := []Title{
		{ID: "1", Type: "movie"},
		{ID: "2", Type: "series"},
	}
	got := filterTitlesByType(in, "series")
	if len(got) != 1 || got[0].ID != "2" {
		t.Fatalf("unexpected: %+v", got)
	}
}