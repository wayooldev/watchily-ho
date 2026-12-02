package streaming

import "testing"

func TestPreferSAAvailability_MX(t *testing.T) {
	if !PreferSAAvailability("MX") {
		t.Fatal("MX should prefer SA availability")
	}
	if PreferSAAvailability("US") {
		t.Fatal("US should use Watchmode availability when plan-enabled")
	}
}

func TestLooksLikeExternalShowID(t *testing.T) {
	if !LooksLikeExternalShowID("tt0145487") {
		t.Fatal("imdb")
	}
	if !LooksLikeExternalShowID("movie/557") {
		t.Fatal("tmdb path")
	}
	if LooksLikeExternalShowID("3171761") {
		t.Fatal("watchmode numeric should not look like SA id")
	}
}

func TestSaShowIDFromWatchmodeDetails(t *testing.T) {
	id := saShowIDFromWatchmodeDetails(map[string]any{
		"imdb_id": "tt0145487",
		"type":    "movie",
	})
	if id != "tt0145487" {
		t.Fatalf("got %q", id)
	}
	id = saShowIDFromWatchmodeDetails(map[string]any{
		"tmdb_id":   1399,
		"tmdb_type": "tv",
		"type":      "tv_series",
	})
	if id != "tv/1399" {
		t.Fatalf("got %q", id)
	}
}

func TestHasSources(t *testing.T) {
	if HasSources(map[string]any{"sources": []any{}}) {
		t.Fatal("empty")
	}
	if !HasSources(map[string]any{"sources": []any{map[string]any{"providerName": "Netflix"}}}) {
		t.Fatal("expected sources")
	}
}

func TestMergeSAOntoMeta(t *testing.T) {
	meta := map[string]any{"id": "1", "name": "Spider-Man", "poster": "http://p"}
	sa := map[string]any{
		"id": "1",
		"sources": []any{
			map[string]any{"providerName": "Netflix", "type": "sub"},
		},
		"availabilitySource": "sa",
	}
	out := mergeSAOntoMeta(meta, sa)
	if !HasSources(out) || out["name"] != "Spider-Man" {
		t.Fatalf("%+v", out)
	}
}

func TestMapSAShowToUnifiedMap_Sources(t *testing.T) {
	show := saShow{
		ID:    "x",
		Title: "Spider-Man",
		StreamingOptions: map[string][]saOption{
			"mx": {
				{
					Type: "subscription",
					Link: "https://netflix.com/title/1",
					Service: &saService{ID: "netflix", Name: "Netflix"},
				},
			},
		},
	}
	out := mapSAShowToUnifiedMap(show, "3171761")
	if out["id"] != "3171761" {
		t.Fatalf("id: %+v", out["id"])
	}
	sources, ok := out["sources"].([]any)
	if !ok || len(sources) != 1 {
		t.Fatalf("sources: %+v", out["sources"])
	}
	src := sources[0].(map[string]any)
	if src["providerName"] != "Netflix" || src["type"] != "sub" {
		t.Fatalf("src: %+v", src)
	}
}
