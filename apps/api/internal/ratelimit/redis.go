package ratelimit

import (
	"context"
	"fmt"
	"net/http"
	"strconv"
	"strings"
	"time"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
	"github.com/redis/go-redis/v9"
)

// Limiter applies fixed-window limits. When Redis is nil, requests are allowed (graceful degrade).
type Limiter struct {
	RDB    *redis.Client
	Prefix string
	Limit  int
	Window time.Duration
}

func (l *Limiter) Allow(ctx context.Context, key string) (bool, error) {
	if l == nil || l.RDB == nil || l.Limit <= 0 {
		return true, nil
	}
	full := fmt.Sprintf("%s:%s", l.Prefix, key)
	n, err := l.RDB.Incr(ctx, full).Result()
	if err != nil {
		// Degrade open on Redis errors.
		return true, nil
	}
	if n == 1 {
		_ = l.RDB.Expire(ctx, full, l.Window).Err()
	}
	return n <= int64(l.Limit), nil
}

// Middleware rate-limits by authenticated user id when present, else client IP.
func (l *Limiter) Middleware(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		ok, _ := l.Allow(r.Context(), subjectKey(r))
		if !ok {
			w.Header().Set("Retry-After", strconv.Itoa(int(l.Window.Seconds())))
			w.Header().Set("Content-Type", "application/json")
			w.WriteHeader(http.StatusTooManyRequests)
			_, _ = w.Write([]byte(`{"error":"rate_limited"}`))
			return
		}
		next.ServeHTTP(w, r)
	})
}

func subjectKey(r *http.Request) string {
	if uid, ok := auth.UserIDFromContext(r.Context()); ok && strings.TrimSpace(uid) != "" {
		return "u:" + uid
	}
	return "ip:" + clientIP(r)
}

func clientIP(r *http.Request) string {
	if xff := r.Header.Get("X-Forwarded-For"); xff != "" {
		parts := strings.Split(xff, ",")
		return strings.TrimSpace(parts[0])
	}
	return r.RemoteAddr
}
