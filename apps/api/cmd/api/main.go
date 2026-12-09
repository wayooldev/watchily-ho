package main

import (
	"context"
	"log"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"strings"
	"syscall"
	"time"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/clerkapi"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/config"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/db"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/httpapi"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/jobs"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/migrate"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/observability"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/ratelimit"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/redisx"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/streaming"
)

func main() {
	cfg := config.Load()
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	logger := slog.Default()
	flushSentry, err := observability.InitSentry(
		cfg.SentryDSN,
		cfg.Environment,
		strings.TrimSpace(os.Getenv("SENTRY_RELEASE")),
		logger,
	)
	if err != nil {
		log.Fatalf("sentry: %v", err)
	}
	defer flushSentry()

	var opts httpapi.Options
	stream := streaming.NewClientFromEnv()
	opts.Streaming = stream

	if cfg.DatabaseURL != "" {
		pool, err := db.Connect(ctx, cfg.DatabaseURL)
		if err != nil {
			log.Fatalf("db: %v", err)
		}
		defer pool.Close()
		opts.Pool = pool

		migDir := os.Getenv("MIGRATIONS_DIR")
		if migDir == "" {
			migDir = "migrations"
		}
		if err := migrate.Up(ctx, pool, migDir); err != nil {
			log.Printf("migrate warning: %v", err)
		} else if n, err := db.CountProfiles(ctx, pool); err == nil {
			log.Printf("db ok; profiles=%d", n)
		}
	} else {
		log.Printf("DATABASE_URL unset; API running without DB")
	}

	if cfg.RedisURL != "" {
		rdb, err := redisx.Connect(ctx, cfg.RedisURL)
		if err != nil {
			log.Printf("redis: %v (continuing without redis)", err)
		} else {
			defer rdb.Close()
			opts.Redis = rdb
			opts.SearchLimiter = &ratelimit.Limiter{
				RDB:    rdb,
				Prefix: "watchily:rl:titles",
				Limit:  60,
				Window: time.Minute,
			}
			if val, err := redisx.RoundTripTTL(ctx, rdb, "watchily:smoke", "1", 10*time.Second); err == nil {
				log.Printf("redis ok; smoke=%s", val)
			}
			if opts.Pool != nil {
				opts.Jobs = jobs.New(rdb, opts.Pool, stream)
			}
		}
	}

	if cfg.ClerkJWKSURL != "" {
		opts.Verifier = auth.NewVerifier(cfg.ClerkJWKSURL)
	} else {
		log.Printf("CLERK_JWKS_URL unset; protected routes disabled")
	}
	if cfg.ClerkSecretKey != "" {
		opts.Clerk = clerkapi.New(cfg.ClerkSecretKey)
	}

	if os.Getenv("WATCHILY_WORKER") == "1" {
		if opts.Jobs == nil {
			log.Fatal("worker requires redis + db")
		}
		log.Printf("starting watchily worker")
		opts.Jobs.RunWorker(ctx)
		return
	}

	srv := httpapi.NewServer(cfg, opts)
	httpSrv := &http.Server{Addr: cfg.Addr, Handler: srv.Handler()}
	go func() {
		log.Printf("watchily-api listening on %s", cfg.Addr)
		if err := httpSrv.ListenAndServe(); err != nil && err != http.ErrServerClosed {
			log.Fatal(err)
		}
	}()
	<-ctx.Done()
	shutdownCtx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
	defer cancel()
	_ = httpSrv.Shutdown(shutdownCtx)
}
