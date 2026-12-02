package httpapi

import (
	"encoding/json"
	"errors"
	"net/http"
	"strings"

	"github.com/jackc/pgx/v5"
	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

func (s *Server) ownList(r *http.Request, listID, userID string) (bool, error) {
	var id string
	err := s.pool.QueryRow(r.Context(), `
		SELECT id::text FROM lists WHERE id = $1::uuid AND user_id = $2
	`, listID, userID).Scan(&id)
	if errors.Is(err, pgx.ErrNoRows) {
		return false, nil
	}
	if err != nil {
		return false, err
	}
	return id != "", nil
}

func (s *Server) handleListItemsGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	listID := r.PathValue("listId")
	owned, err := s.ownList(r, listID, userID)
	if err != nil || !owned {
		writeJSON(w, http.StatusNotFound, map[string]any{"items": []any{}})
		return
	}
	rows, err := s.pool.Query(r.Context(), `
		SELECT id::text, title_id, title_type, added_at, position
		FROM list_items WHERE list_id = $1::uuid ORDER BY position ASC
	`, listID)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
		return
	}
	defer rows.Close()
	type item struct {
		ID        string `json:"id"`
		TitleID   string `json:"title_id"`
		TitleType string `json:"title_type"`
		Position  int    `json:"position"`
	}
	out := make([]item, 0)
	for rows.Next() {
		var it item
		var added any
		if err := rows.Scan(&it.ID, &it.TitleID, &it.TitleType, &added, &it.Position); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "scan"})
			return
		}
		out = append(out, it)
	}
	writeJSON(w, http.StatusOK, map[string]any{"items": out})
}

type addItemBody struct {
	TitleID   string `json:"title_id"`
	TitleType string `json:"title_type"`
}

func (s *Server) handleListItemsPost(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	listID := r.PathValue("listId")
	owned, err := s.ownList(r, listID, userID)
	if err != nil || !owned {
		writeJSON(w, http.StatusNotFound, map[string]string{"error": "Not found"})
		return
	}
	var body addItemBody
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil || strings.TrimSpace(body.TitleID) == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "title_id required"})
		return
	}
	if body.TitleType == "" {
		body.TitleType = "movie"
	}
	tx, err := s.pool.Begin(r.Context())
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "tx"})
		return
	}
	defer func() { _ = tx.Rollback(r.Context()) }()
	if _, err := tx.Exec(r.Context(), `UPDATE list_items SET position = position + 1 WHERE list_id = $1::uuid`, listID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "bump"})
		return
	}
	var id string
	if err := tx.QueryRow(r.Context(), `
		INSERT INTO list_items (list_id, title_id, title_type, position)
		VALUES ($1::uuid, $2, $3, 0)
		ON CONFLICT (list_id, title_id) DO UPDATE SET title_type = EXCLUDED.title_type
		RETURNING id::text
	`, listID, body.TitleID, body.TitleType).Scan(&id); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "insert"})
		return
	}
	if err := tx.Commit(r.Context()); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "commit"})
		return
	}
	if s.jobs != nil {
		_ = s.jobs.EnqueueEnrich(r.Context(), body.TitleID, body.TitleType)
	}
	writeJSON(w, http.StatusOK, map[string]any{"id": id, "title_id": body.TitleID, "title_type": body.TitleType})
}

func (s *Server) handleListItemsDelete(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	listID := r.PathValue("listId")
	owned, err := s.ownList(r, listID, userID)
	if err != nil || !owned {
		writeJSON(w, http.StatusNotFound, map[string]string{"error": "Not found"})
		return
	}
	titleID := r.URL.Query().Get("title_id")
	if titleID == "" {
		var body addItemBody
		_ = json.NewDecoder(r.Body).Decode(&body)
		titleID = body.TitleID
	}
	if titleID == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "title_id required"})
		return
	}
	_, err = s.pool.Exec(r.Context(), `
		DELETE FROM list_items WHERE list_id = $1::uuid AND title_id = $2
	`, listID, titleID)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "delete"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
}

type reorderBody struct {
	OrderedIDs []string `json:"ordered_ids"`
}

func (s *Server) handleListItemsReorder(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	listID := r.PathValue("listId")
	owned, err := s.ownList(r, listID, userID)
	if err != nil || !owned {
		writeJSON(w, http.StatusNotFound, map[string]string{"error": "Not found"})
		return
	}
	var body reorderBody
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid json"})
		return
	}
	tx, err := s.pool.Begin(r.Context())
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "tx"})
		return
	}
	defer func() { _ = tx.Rollback(r.Context()) }()
	for i, id := range body.OrderedIDs {
		if _, err := tx.Exec(r.Context(), `
			UPDATE list_items SET position = $3 WHERE id = $1::uuid AND list_id = $2::uuid
		`, id, listID, i); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "update"})
			return
		}
	}
	if err := tx.Commit(r.Context()); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "commit"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
}

// GET /api/lists/items?title_ids=a,b or ?title_id=a — membership map for current user.
func (s *Server) handleListsItemsMembershipGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusOK, map[string]any{"listIdsByTitle": map[string][]string{}})
		return
	}
	raw := r.URL.Query().Get("title_ids")
	if raw == "" {
		raw = r.URL.Query().Get("title_id")
	}
	titleIDs := make([]string, 0)
	for _, part := range strings.Split(raw, ",") {
		id := strings.TrimSpace(part)
		if id != "" {
			titleIDs = append(titleIDs, id)
		}
	}
	listIdsByTitle := map[string][]string{}
	for _, id := range titleIDs {
		listIdsByTitle[id] = []string{}
	}
	if len(titleIDs) == 0 {
		writeJSON(w, http.StatusOK, map[string]any{"listIdsByTitle": listIdsByTitle})
		return
	}
	rows, err := s.pool.Query(r.Context(), `
		SELECT li.title_id, li.list_id::text
		FROM list_items li
		INNER JOIN lists l ON l.id = li.list_id
		WHERE l.user_id = $1 AND li.title_id = ANY($2)
	`, userID, titleIDs)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
		return
	}
	defer rows.Close()
	for rows.Next() {
		var titleID, listID string
		if err := rows.Scan(&titleID, &listID); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "scan"})
			return
		}
		listIdsByTitle[titleID] = append(listIdsByTitle[titleID], listID)
	}
	writeJSON(w, http.StatusOK, map[string]any{"listIdsByTitle": listIdsByTitle})
}

func (s *Server) handleListsReorder(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body reorderBody
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "invalid json"})
		return
	}
	tx, err := s.pool.Begin(r.Context())
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "tx"})
		return
	}
	defer func() { _ = tx.Rollback(r.Context()) }()
	for i, id := range body.OrderedIDs {
		if _, err := tx.Exec(r.Context(), `
			UPDATE lists SET position = $3 WHERE id = $1::uuid AND user_id = $2
		`, id, userID, i); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "update"})
			return
		}
	}
	if err := tx.Commit(r.Context()); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "commit"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
}
