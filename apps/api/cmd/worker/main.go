package main

import (
	"context"
	"log"
	"os"
	"os/signal"
	"syscall"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/config"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/db"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/jobs"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/redisx"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/streaming"
)

func main() {
	cfg := config.Load()
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	pool, err := db.Connect(ctx, cfg.DatabaseURL)
	if err != nil {
		log.Fatal(err)
	}
	defer pool.Close()
	rdb, err := redisx.Connect(ctx, cfg.RedisURL)
	if err != nil {
		log.Fatal(err)
	}
	defer rdb.Close()

	q := jobs.New(rdb, pool, streaming.NewClientFromEnv())
	log.Printf("watchily-worker started")
	q.RunWorker(ctx)
}
