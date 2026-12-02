package jobs

import (
	"context"
	"encoding/json"
	"fmt"
	"log"
	"strings"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/streaming"
	"github.com/redis/go-redis/v9"
)

const enrichQueue = "watchily:jobs:enrich"

type EnrichPayload struct {
	TitleID   string `json:"title_id"`
	TitleType string `json:"title_type"`
	Country   string `json:"country,omitempty"`
}

type Queue struct {
	rdb       *redis.Client
	pool      *pgxpool.Pool
	streaming *streaming.Client
}

func New(rdb *redis.Client, pool *pgxpool.Pool, streaming *streaming.Client) *Queue {
	return &Queue{rdb: rdb, pool: pool, streaming: streaming}
}

func (q *Queue) EnqueueEnrich(ctx context.Context, titleID, titleType string) error {
	if q == nil || q.rdb == nil {
		return nil
	}
	country := "MX"
	if len(titleType) == 2 && strings.ToUpper(titleType) == titleType {
		// callers sometimes pass country in the second arg
		country = titleType
	}
	b, err := json.Marshal(EnrichPayload{TitleID: titleID, TitleType: titleType, Country: country})
	if err != nil {
		return err
	}
	return q.rdb.LPush(ctx, enrichQueue, b).Err()
}

func (q *Queue) RunWorker(ctx context.Context) {
	if q == nil || q.rdb == nil {
		return
	}
	log.Printf("worker listening on %s", enrichQueue)
	for {
		select {
		case <-ctx.Done():
			return
		default:
		}
		res, err := q.rdb.BRPop(ctx, 5*time.Second, enrichQueue).Result()
		if err == redis.Nil || err != nil {
			continue
		}
		if len(res) < 2 {
			continue
		}
		var p EnrichPayload
		if err := json.Unmarshal([]byte(res[1]), &p); err != nil {
			log.Printf("worker bad payload: %v", err)
			continue
		}
		if err := q.processEnrich(ctx, p); err != nil {
			log.Printf("worker enrich %s: %v", p.TitleID, err)
		}
	}
}

func (q *Queue) processEnrich(ctx context.Context, p EnrichPayload) error {
	country := strings.ToUpper(strings.TrimSpace(p.Country))
	if country == "" {
		country = "MX"
	}
	details, err := q.streaming.Details(ctx, p.TitleID)
	if err != nil {
		return err
	}
	sources, err := q.streaming.Sources(ctx, p.TitleID, country)
	if err != nil {
		return err
	}
	if details == nil {
		details = map[string]any{}
	}
	if len(sources) > 0 {
		anySources := make([]any, 0, len(sources))
		for _, src := range sources {
			anySources = append(anySources, src)
		}
		details["sources"] = anySources
	}
	details["id"] = p.TitleID
	payload, err := json.Marshal(details)
	if err != nil {
		return err
	}
	_, err = q.pool.Exec(ctx, `
		INSERT INTO title_availability_cache (title_id, country_code, payload, refreshed_at)
		VALUES ($1, $2, $3::jsonb, now())
		ON CONFLICT (title_id, country_code) DO UPDATE
		SET payload = EXCLUDED.payload, refreshed_at = now()
	`, p.TitleID, country, string(payload))
	if err != nil {
		return fmt.Errorf("cache upsert: %w", err)
	}
	log.Printf("enriched title %s (%d sources)", p.TitleID, len(sources))
	return nil
}
