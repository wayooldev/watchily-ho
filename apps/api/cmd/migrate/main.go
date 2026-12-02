package main

import (
	"context"
	"log"
	"os"
	"path/filepath"
	"time"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/config"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/db"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/migrate"
)

func main() {
	cfg := config.Load()
	ctx, cancel := context.WithTimeout(context.Background(), 2*time.Minute)
	defer cancel()

	pool, err := db.Connect(ctx, cfg.DatabaseURL)
	if err != nil {
		log.Fatal(err)
	}
	defer pool.Close()

	dir := os.Getenv("MIGRATIONS_DIR")
	if dir == "" {
		dir = "migrations"
		if _, err := os.Stat(dir); err != nil {
			dir = filepath.Join("apps", "api", "migrations")
		}
	}
	if err := migrate.Up(ctx, pool, dir); err != nil {
		log.Fatal(err)
	}
	log.Printf("migrations applied from %s", dir)
}
