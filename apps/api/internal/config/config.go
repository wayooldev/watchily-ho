package config

import (
	"os"
	"strconv"
	"strings"
)

type Config struct {
	Addr           string
	DatabaseURL    string
	RedisURL       string
	ClerkSecretKey string
	ClerkJWKSURL   string
	CORSOrigins    []string
	WebhookSecret  string
	Environment    string
	SentryDSN      string
}

func Load() Config {
	loadDotEnv()
	addr := getenv("ADDR", ":8080")
	origins := splitCSV(getenv("CORS_ORIGINS", "http://localhost:5173,https://watchily.wayool.com"))
	jwks := strings.TrimSpace(os.Getenv("CLERK_JWKS_URL"))
	if jwks == "" {
		issuer := strings.TrimRight(strings.TrimSpace(os.Getenv("CLERK_ISSUER")), "/")
		if issuer != "" {
			jwks = issuer + "/.well-known/jwks.json"
		}
	}
	return Config{
		Addr:           addr,
		DatabaseURL:    os.Getenv("DATABASE_URL"),
		// Empty REDIS_URL disables Redis (local without tunnel). VPS sets compose URL.
		RedisURL:       strings.TrimSpace(os.Getenv("REDIS_URL")),
		ClerkSecretKey: os.Getenv("CLERK_SECRET_KEY"),
		ClerkJWKSURL:   jwks,
		CORSOrigins:    origins,
		WebhookSecret:  firstNonEmpty(os.Getenv("CLERK_WEBHOOK_SECRET"), os.Getenv("CLERK_WEBHOOK_SIGNING_SECRET")),
		Environment:    getenv("APP_ENV", "development"),
		SentryDSN:      strings.TrimSpace(firstNonEmpty(os.Getenv("SENTRY_DSN"), os.Getenv("GO_SENTRY_DSN"))),
	}
}

func getenv(key, fallback string) string {
	if v := os.Getenv(key); v != "" {
		return v
	}
	return fallback
}

func firstNonEmpty(vals ...string) string {
	for _, v := range vals {
		if strings.TrimSpace(v) != "" {
			return v
		}
	}
	return ""
}

func splitCSV(s string) []string {
	parts := strings.Split(s, ",")
	out := make([]string, 0, len(parts))
	for _, p := range parts {
		p = strings.TrimSpace(p)
		if p != "" {
			out = append(out, p)
		}
	}
	return out
}

func EnvBool(key string, fallback bool) bool {
	v := os.Getenv(key)
	if v == "" {
		return fallback
	}
	b, err := strconv.ParseBool(v)
	if err != nil {
		return fallback
	}
	return b
}
