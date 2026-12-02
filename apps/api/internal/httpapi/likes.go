package httpapi

import (
	"encoding/json"
	"net/http"
	"strings"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

func (s *Server) handleLikesGet(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusOK, map[string]any{"likedIds": []string{}})
		return
	}

	idsParam := strings.TrimSpace(r.URL.Query().Get("ids"))
	idList := make([]string, 0)
	if idsParam != "" {
		for _, part := range strings.Split(idsParam, ",") {
			id := strings.TrimSpace(part)
			if id != "" {
				idList = append(idList, id)
			}
		}
	}

	likedIds := make([]string, 0)
	if len(idList) > 0 {
		rows, err := s.pool.Query(r.Context(), `
			SELECT title_id
			FROM likes
			WHERE user_id = $1 AND title_id = ANY($2)
		`, userID, idList)
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
			return
		}
		defer rows.Close()
		for rows.Next() {
			var titleID string
			if err := rows.Scan(&titleID); err != nil {
				writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "scan"})
				return
			}
			likedIds = append(likedIds, titleID)
		}
	} else {
		rows, err := s.pool.Query(r.Context(), `
			SELECT title_id
			FROM likes WHERE user_id = $1 ORDER BY created_at DESC
		`, userID)
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "query"})
			return
		}
		defer rows.Close()
		for rows.Next() {
			var titleID string
			if err := rows.Scan(&titleID); err != nil {
				writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "scan"})
				return
			}
			likedIds = append(likedIds, titleID)
		}
	}

	writeJSON(w, http.StatusOK, map[string]any{"likedIds": likedIds})
}

type likeBody struct {
	TitleID   string `json:"title_id"`
	TitleType string `json:"title_type"`
}

func (s *Server) upsertLike(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body likeBody
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil || body.TitleID == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "title_id required"})
		return
	}
	if body.TitleType == "" {
		body.TitleType = "movie"
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}
	_, err := s.pool.Exec(r.Context(), `
		INSERT INTO likes (user_id, title_id, title_type)
		VALUES ($1, $2, $3)
		ON CONFLICT (user_id, title_id) DO UPDATE SET title_type = EXCLUDED.title_type
	`, userID, body.TitleID, body.TitleType)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "upsert"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
}

func (s *Server) handleLikesPut(w http.ResponseWriter, r *http.Request) {
	s.upsertLike(w, r)
}

func (s *Server) handleLikesPost(w http.ResponseWriter, r *http.Request) {
	s.upsertLike(w, r)
}

func (s *Server) handleLikesDelete(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	titleID := r.URL.Query().Get("title_id")
	if titleID == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "title_id required"})
		return
	}
	_, err := s.pool.Exec(r.Context(), `
		DELETE FROM likes WHERE user_id=$1 AND title_id=$2
	`, userID, titleID)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "delete"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
}
