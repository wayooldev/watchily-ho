package httpapi

import (
	"encoding/json"
	"io"
	"net/http"

	svix "github.com/svix/svix-webhooks/go"
)

func (s *Server) handleClerkWebhook(w http.ResponseWriter, r *http.Request) {
	if s.cfg.WebhookSecret == "" {
		writeJSON(w, http.StatusServiceUnavailable, map[string]string{"error": "webhook not configured"})
		return
	}
	body, err := io.ReadAll(r.Body)
	if err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "body"})
		return
	}
	wh, err := svix.NewWebhook(s.cfg.WebhookSecret)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "webhook init"})
		return
	}
	headers := http.Header{}
	for _, k := range []string{"svix-id", "svix-timestamp", "svix-signature"} {
		headers.Set(k, r.Header.Get(k))
	}
	if err := wh.Verify(body, headers); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "Invalid webhook"})
		return
	}

	var event struct {
		Type string `json:"type"`
		Data struct {
			ID                    string `json:"id"`
			Username              string `json:"username"`
			FirstName             string `json:"first_name"`
			LastName              string `json:"last_name"`
			ImageURL              string `json:"image_url"`
			PrimaryEmailAddressID string `json:"primary_email_address_id"`
			EmailAddresses        []struct {
				ID           string `json:"id"`
				EmailAddress string `json:"email_address"`
			} `json:"email_addresses"`
		} `json:"data"`
	}
	if err := json.Unmarshal(body, &event); err != nil {
		writeJSON(w, http.StatusBadRequest, map[string]string{"error": "json"})
		return
	}
	if event.Type != "user.created" && event.Type != "user.updated" {
		writeJSON(w, http.StatusOK, map[string]any{"ok": true})
		return
	}
	user := event.Data
	var email *string
	for _, e := range user.EmailAddresses {
		if e.ID == user.PrimaryEmailAddressID || email == nil {
			v := e.EmailAddress
			email = &v
		}
	}
	display := user.Username
	if user.FirstName != "" || user.LastName != "" {
		display = (user.FirstName + " " + user.LastName)
	}
	if display == "" && email != nil {
		display = *email
	}
	var avatar *string
	if user.ImageURL != "" {
		avatar = &user.ImageURL
	}
	_, err = s.pool.Exec(r.Context(), `
		INSERT INTO profiles (id, email, display_name, avatar_url, country_code)
		VALUES ($1, $2, $3, $4, 'MX')
		ON CONFLICT (id) DO UPDATE SET
		  email = EXCLUDED.email,
		  display_name = EXCLUDED.display_name,
		  avatar_url = EXCLUDED.avatar_url,
		  updated_at = now()
	`, user.ID, email, display, avatar)
	if err != nil {
		writeJSON(w, http.StatusInternalServerError, map[string]string{"error": "upsert"})
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"ok": true})
}
