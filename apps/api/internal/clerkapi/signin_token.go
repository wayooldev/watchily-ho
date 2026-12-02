package clerkapi

import (
	"bytes"
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"time"
)

type Client struct {
	secret string
	http   *http.Client
}

func New(secret string) *Client {
	return &Client{
		secret: secret,
		http:   &http.Client{Timeout: 10 * time.Second},
	}
}

func (c *Client) CreateSignInToken(ctx context.Context, userID string, expiresInSeconds int) (string, error) {
	if c == nil || c.secret == "" {
		return "", fmt.Errorf("clerk secret missing")
	}
	if expiresInSeconds <= 0 {
		expiresInSeconds = 300
	}
	payload, _ := json.Marshal(map[string]any{
		"user_id":            userID,
		"expires_in_seconds": expiresInSeconds,
	})
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, "https://api.clerk.com/v1/sign_in_tokens", bytes.NewReader(payload))
	if err != nil {
		return "", err
	}
	req.Header.Set("Authorization", "Bearer "+c.secret)
	req.Header.Set("Content-Type", "application/json")
	res, err := c.http.Do(req)
	if err != nil {
		return "", err
	}
	defer res.Body.Close()
	if res.StatusCode >= 300 {
		return "", fmt.Errorf("clerk sign_in_tokens status %d", res.StatusCode)
	}
	var out struct {
		Token string `json:"token"`
	}
	if err := json.NewDecoder(res.Body).Decode(&out); err != nil {
		return "", err
	}
	if out.Token == "" {
		return "", fmt.Errorf("empty clerk token")
	}
	return out.Token, nil
}
