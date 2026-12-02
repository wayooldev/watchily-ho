package httpapi

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

type listRow struct {
	ID        string     `json:"id"`
	Name      string     `json:"name"`
	IsPublic  *bool      `json:"is_public"`
	CreatedAt *time.Time `json:"created_at"`
	Position  int        `json:"position"`
	ItemCount int64      `json:"item_count"`
}

func (s *Server) handleListsGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}

	rows, err := s.pool.Query(r.Context(), `
		SELECT l.id::text, l.name, l.is_public, l.created_at, l.position,
		       COUNT(li.id) AS item_count
		FROM lists l
		LEFT JOIN list_items li ON li.list_id = l.id
		WHERE l.user_id = $1
		GROUP BY l.id
		ORDER BY l.position ASC
	`, userID)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
		return
	}
	defer rows.Close()

	out := make([]listRow, 0)
	for rows.Next() {
		var row listRow
		if err := rows.Scan(&row.ID, &row.Name, &row.IsPublic, &row.CreatedAt, &row.Position, &row.ItemCount); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "scan"})
			return
		}
		out = append(out, row)
	}
	writeJSON(w, http.StatusOK, map[string]any{"lists": out})
}

type createListBody struct {
	Name     string `json:"name"`
	IsPublic bool   `json:"is_public"`
}

func (s *Server) handleListsPost(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}

	var body createListBody
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid json"})
		return
	}
	name := strings.TrimSpace(body.Name)
	if name == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "name required"})
		return
	}

	tx, err := s.pool.Begin(r.Context())
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "tx"})
		return
	}
	defer func() { _ = tx.Rollback(r.Context()) }()

	if _, err := tx.Exec(r.Context(), `
		UPDATE lists SET position = position + 1 WHERE user_id = $1
	`, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "bump"})
		return
	}

	var (
		id       string
		outName  string
		isPublic bool
		position int
	)
	if err := tx.QueryRow(r.Context(), `
		INSERT INTO lists (user_id, name, is_public, position)
		VALUES ($1, $2, $3, 0)
		RETURNING id::text, name, COALESCE(is_public, false), position
	`, userID, name, body.IsPublic).Scan(&id, &outName, &isPublic, &position); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "insert"})
		return
	}
	if err := tx.Commit(r.Context()); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "commit"})
		return
	}

	writeJSON(w, http.StatusOK, map[string]any{
		"id":        id,
		"name":      outName,
		"is_public": isPublic,
		"position":  position,
	})
}

func ensureProfile(ctx context.Context, pool *pgxpool.Pool, userID string) error {
	_, err := pool.Exec(ctx, `
		INSERT INTO profiles (id) VALUES ($1)
		ON CONFLICT (id) DO NOTHING
	`, userID)
	return err
}
