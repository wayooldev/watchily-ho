package httpapi

import (
	"context"
	"encoding/json"
	"net/http"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/clerkapi"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/config"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/jobs"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/observability"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/ratelimit"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/streaming"
	"github.com/redis/go-redis/v9"
)

type Server struct {
	cfg           config.Config
	mux           *http.ServeMux
	pool          *pgxpool.Pool
	rdb           *redis.Client
	verifier      *auth.Verifier
	streaming     *streaming.Client
	jobs          *jobs.Queue
	clerk         *clerkapi.Client
	searchLimiter *ratelimit.Limiter
}

type Options struct {
	Pool          *pgxpool.Pool
	Redis         *redis.Client
	Verifier      *auth.Verifier
	Streaming     *streaming.Client
	Jobs          *jobs.Queue
	Clerk         *clerkapi.Client
	SearchLimiter *ratelimit.Limiter
}

func NewServer(cfg config.Config, opts Options) *Server {
	s := &Server{
		cfg:           cfg,
		mux:           http.NewServeMux(),
		pool:          opts.Pool,
		rdb:           opts.Redis,
		verifier:      opts.Verifier,
		streaming:     opts.Streaming,
		jobs:          opts.Jobs,
		clerk:         opts.Clerk,
		searchLimiter: opts.SearchLimiter,
	}
	if s.streaming == nil {
		s.streaming = streaming.NewClientFromEnv()
	}
	s.routes()
	return s
}

func (s *Server) Handler() http.Handler {
	return observability.HTTPMiddleware(s.withCORS(s.mux))
}

func (s *Server) wrapSearch(h http.Handler) http.Handler {
	if s.searchLimiter == nil {
		return h
	}
	return s.searchLimiter.Middleware(h)
}

func (s *Server) routes() {
	s.mux.HandleFunc("GET /healthz", s.handleHealth)
	s.mux.HandleFunc("GET /api/healthz", s.handleHealth)
	s.mux.HandleFunc("GET /ready", s.handleReady)
	s.mux.HandleFunc("GET /api/ready", s.handleReady)
	s.mux.HandleFunc("GET /api/openapi.json", s.handleOpenAPI)

	if s.pool != nil {
		s.mux.HandleFunc("POST /api/auth/pair/start", s.handlePairStart)
		s.mux.HandleFunc("GET /api/auth/pair/status", s.handlePairStatus)
		s.mux.HandleFunc("POST /api/auth/pair/exchange", s.handlePairExchange)
		s.mux.HandleFunc("POST /api/webhooks/clerk", s.handleClerkWebhook)
	}
	if s.verifier != nil && s.pool != nil {
		authz := s.verifier.Middleware
		s.mux.Handle("GET /api/lists", authz(http.HandlerFunc(s.handleListsGet)))
		s.mux.Handle("POST /api/lists", authz(http.HandlerFunc(s.handleListsPost)))
		s.mux.Handle("POST /api/lists/reorder", authz(http.HandlerFunc(s.handleListsReorder)))
		s.mux.Handle("GET /api/lists/{listId}/items", authz(http.HandlerFunc(s.handleListItemsGet)))
		s.mux.Handle("POST /api/lists/{listId}/items", authz(http.HandlerFunc(s.handleListItemsPost)))
		s.mux.Handle("DELETE /api/lists/{listId}/items", authz(http.HandlerFunc(s.handleListItemsDelete)))
		s.mux.Handle("POST /api/lists/{listId}/items/reorder", authz(http.HandlerFunc(s.handleListItemsReorder)))
		s.mux.Handle("GET /api/profile", authz(http.HandlerFunc(s.handleProfileGet)))
		s.mux.Handle("PATCH /api/profile", authz(http.HandlerFunc(s.handleProfilePatch)))
		s.mux.Handle("GET /api/profile/providers", authz(http.HandlerFunc(s.handleProvidersGet)))
		s.mux.Handle("PUT /api/profile/providers", authz(http.HandlerFunc(s.handleProvidersPut)))
		s.mux.Handle("GET /api/library/boot", authz(http.HandlerFunc(s.handleLibraryBoot)))
		s.mux.Handle("GET /api/library/prefs", authz(http.HandlerFunc(s.handleLibraryPrefsGet)))
		s.mux.Handle("PATCH /api/library/prefs", authz(http.HandlerFunc(s.handleLibraryPrefsPatch)))
		s.mux.Handle("GET /api/likes", authz(http.HandlerFunc(s.handleLikesGet)))
		s.mux.Handle("PUT /api/likes", authz(http.HandlerFunc(s.handleLikesPut)))
		s.mux.Handle("POST /api/likes", authz(http.HandlerFunc(s.handleLikesPost)))
		s.mux.Handle("DELETE /api/likes", authz(http.HandlerFunc(s.handleLikesDelete)))
		s.mux.Handle("GET /api/lists/items", authz(http.HandlerFunc(s.handleListsItemsMembershipGet)))
		s.mux.Handle("GET /api/watch-status", authz(http.HandlerFunc(s.handleWatchStatusGet)))
		s.mux.Handle("PUT /api/watch-status", authz(http.HandlerFunc(s.handleWatchStatusPut)))
		s.mux.Handle("GET /api/titles/search", authz(s.wrapSearch(http.HandlerFunc(s.handleTitlesSearch))))
		s.mux.Handle("GET /api/titles/popular", authz(s.wrapSearch(http.HandlerFunc(s.handleTitlesPopular))))
		s.mux.Handle("GET /api/titles/{id}", authz(http.HandlerFunc(s.handleTitleGet)))
		s.mux.Handle("GET /api/titles/{id}/sources", authz(http.HandlerFunc(s.handleTitleSources)))
		s.mux.Handle("POST /api/library/titles/enrich", authz(http.HandlerFunc(s.handleLibraryEnrich)))
		s.mux.Handle("POST /api/auth/pair/claim", authz(http.HandlerFunc(s.handlePairClaim)))
		s.mux.Handle("POST /api/push/subscribe", authz(http.HandlerFunc(s.handlePushSubscribe)))
		s.mux.Handle("POST /api/push/test", authz(http.HandlerFunc(s.handlePushTest)))
		s.mux.Handle("POST /api/push/android", authz(http.HandlerFunc(s.handlePushAndroid)))
	}
}

func (s *Server) handleHealth(w http.ResponseWriter, r *http.Request) {
	writeJSON(w, http.StatusOK, map[string]any{
		"ok":      true,
		"service": "watchily-api",
		"time":    time.Now().UTC().Format(time.RFC3339),
		"db":      s.pool != nil,
		"redis":   s.rdb != nil,
	})
}

func (s *Server) handleReady(w http.ResponseWriter, r *http.Request) {
	ctx, cancel := context.WithTimeout(r.Context(), 2*time.Second)
	defer cancel()
	if s.pool != nil {
		if err := s.pool.Ping(ctx); err != nil {
			writeJSON(w, http.StatusServiceUnavailable, map[string]any{
				"ok":    false,
				"error": "database_unavailable",
			})
			return
		}
	}
	if s.rdb != nil {
		if err := s.rdb.Ping(ctx).Err(); err != nil {
			writeJSON(w, http.StatusServiceUnavailable, map[string]any{
				"ok":    false,
				"error": "redis_unavailable",
			})
			return
		}
	}
	writeJSON(w, http.StatusOK, map[string]any{
		"ok":      true,
		"service": "watchily-api",
	})
}

func writeJSON(w http.ResponseWriter, status int, body any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(body)
}

func (s *Server) withCORS(next http.Handler) http.Handler {
	allowed := map[string]struct{}{}
	for _, o := range s.cfg.CORSOrigins {
		allowed[o] = struct{}{}
	}
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		origin := r.Header.Get("Origin")
		if origin != "" {
			if _, ok := allowed[origin]; ok || len(allowed) == 0 {
				w.Header().Set("Access-Control-Allow-Origin", origin)
				w.Header().Set("Vary", "Origin")
				w.Header().Set("Access-Control-Allow-Headers", "Authorization, Content-Type, sentry-trace, baggage")
				w.Header().Set("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS")
			}
		}
		if r.Method == http.MethodOptions {
			w.WriteHeader(http.StatusNoContent)
			return
		}
		next.ServeHTTP(w, r)
	})
}
