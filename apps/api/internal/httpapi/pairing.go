package httpapi

import (
	"crypto/rand"
	"encoding/json"
	"fmt"
	"math/big"
	"net/http"
	"time"

	"github.com/mauricioabh/watchily-ho/apps/api/internal/auth"
)

func randomPairCode() (string, error) {
	const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
	out := make([]byte, 6)
	for i := range out {
		n, err := rand.Int(rand.Reader, big.NewInt(int64(len(alphabet))))
		if err != nil {
			return "", err
		}
		out[i] = alphabet[n.Int64()]
	}
	return string(out), nil
}

func (s *Server) handlePairStart(w http.ResponseWriter, r *http.Request) {
	code, err := randomPairCode()
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "code"})
		return
	}
	expires := time.Now().UTC().Add(10 * time.Minute)
	_, err = s.pool.Exec(r.Context(), `
		INSERT INTO pairing_codes (code, expires_at)
		VALUES ($1, $2)
		ON CONFLICT (code) DO UPDATE SET expires_at = EXCLUDED.expires_at, user_id = NULL, clerk_sign_in_token = NULL, exchange_token = NULL
	`, code, expires)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "insert"})
		return
	}
	if s.rdb != nil {
		_ = s.rdb.Set(r.Context(), "pair:"+code, "pending", 10*time.Minute).Err()
	}
	writeJSON(w, http.StatusOK, map[string]any{
		"code":       code,
		"expires_at": expires.Format(time.RFC3339),
	})
}

type pairClaimBody struct {
	Code string `json:"code"`
}

func (s *Server) handlePairClaim(w http.ResponseWriter, r *http.Request) {
	userID, ok := auth.UserIDFromContext(r.Context())
	if !ok {
		writeJSON(w, http.StatusUnauthorized, map[string]string{"error": "Unauthorized"})
		return
	}
	var body pairClaimBody
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil || body.Code == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "code required"})
		return
	}
	if err := ensureProfile(r.Context(), s.pool, userID); err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "profile"})
		return
	}

	ticket := fmt.Sprintf("pending-ticket:%s:%s", body.Code, userID)
	if s.clerk != nil {
		if tok, err := s.clerk.CreateSignInToken(r.Context(), userID, 300); err == nil && tok != "" {
			ticket = tok
		}
	}
	tag, err := s.pool.Exec(r.Context(), `
		UPDATE pairing_codes
		SET user_id = $2, clerk_sign_in_token = $3
		WHERE code = $1 AND expires_at > now() AND user_id IS NULL
	`, body.Code, userID, ticket)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "claim"})
		return
	}
	if tag.RowsAffected() == 0 {
		writeJSON(w, http.StatusConflict, map[string]string{"error": "invalid or claimed code"})
		return
	}
	if s.rdb != nil {
		_ = s.rdb.Set(r.Context(), "pair:"+body.Code, "claimed", 10*time.Minute).Err()
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true, "code": body.Code})
}

func (s *Server) handlePairStatus(w http.ResponseWriter, r *http.Request) {
	code := r.URL.Query().Get("code")
	if code == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "code required"})
		return
	}
	var (
		userID *string
		exp    time.Time
	)
	err := s.pool.QueryRow(r.Context(), `
		SELECT user_id, expires_at FROM pairing_codes WHERE code = $1
	`, code).Scan(&userID, &exp)
	if err != nil {
		writeJSON(w, http.StatusNotFound, map[string]string{"error": "not found"})
		return
	}
	status := "pending"
	if time.Now().After(exp) {
		status = "expired"
	} else if userID != nil {
		status = "claimed"
	}
	writeJSON(w, http.StatusOK, map[string]any{
		"code":       code,
		"status":     status,
		"expires_at": exp.Format(time.RFC3339),
	})
}

func (s *Server) handlePairExchange(w http.ResponseWriter, r *http.Request) {
	var body pairClaimBody
	if err := json.NewDecoder(r.Body).Decode(&body); err != nil || body.Code == "" {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "code required"})
		return
	}
	var (
		token *string
		exp   time.Time
	)
	err := s.pool.QueryRow(r.Context(), `
		SELECT clerk_sign_in_token, expires_at FROM pairing_codes
		WHERE code = $1 AND user_id IS NOT NULL
	`, body.Code).Scan(&token, &exp)
	if err != nil || token == nil {
		writeJSON(w, http.StatusConflict, map[string]string{"error": "not claimed"})
		return
	}
	if time.Now().After(exp) {
		writeJSON(w, http.StatusGone, map[string]string{"error": "expired"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{
		"ticket": *token,
	})
}
