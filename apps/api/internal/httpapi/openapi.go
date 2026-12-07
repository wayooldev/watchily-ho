package httpapi

import "net/http"

const openAPIDoc = `{
  "openapi": "3.0.3",
  "info": {"title": "Watchily API", "version": "1.0.0"},
  "paths": {
    "/healthz": {"get": {"summary": "Health"}},
    "/api/lists": {"get": {"summary": "List lists"}, "post": {"summary": "Create list"}},
    "/api/lists/reorder": {"post": {"summary": "Reorder lists"}},
    "/api/lists/{listId}/items": {"get": {"summary": "List items"}, "post": {"summary": "Add item"}, "delete": {"summary": "Remove item"}},
    "/api/lists/{listId}/items/reorder": {"post": {"summary": "Reorder items"}},
    "/api/profile": {"get": {"summary": "Get profile"}, "patch": {"summary": "Update profile"}},
    "/api/profile/providers": {"get": {"summary": "Providers"}, "put": {"summary": "Set providers"}},
    "/api/library/boot": {"get": {"summary": "Library bootstrap (lists+cache titles)"}},
    "/api/library/prefs": {"get": {"summary": "Library prefs"}, "patch": {"summary": "Update prefs"}},
    "/api/likes": {"get": {"summary": "Likes"}, "put": {"summary": "Like"}, "delete": {"summary": "Unlike"}},
    "/api/watch-status": {"get": {"summary": "Statuses"}, "put": {"summary": "Set status"}},
    "/api/titles/search": {"get": {"summary": "Search titles"}},
    "/api/titles/popular": {"get": {"summary": "Popular titles"}},
    "/api/titles/{id}": {"get": {"summary": "Title details"}},
    "/api/titles/{id}/sources": {"get": {"summary": "Title sources"}},
    "/api/library/titles/enrich": {"post": {"summary": "Enqueue enrich"}},
    "/api/auth/pair/start": {"post": {"summary": "Start pairing"}},
    "/api/auth/pair/claim": {"post": {"summary": "Claim pairing"}},
    "/api/auth/pair/status": {"get": {"summary": "Pairing status"}},
    "/api/auth/pair/exchange": {"post": {"summary": "Exchange pairing"}},
    "/api/webhooks/clerk": {"post": {"summary": "Clerk webhook"}},
    "/api/push/subscribe": {"post": {"summary": "Push subscribe"}},
    "/api/push/test": {"post": {"summary": "Push test"}},
    "/api/push/android": {"post": {"summary": "Android push token"}}
  }
}`

func (s *Server) handleOpenAPI(w http.ResponseWriter, r *http.Request) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(http.StatusOK)
	_, _ = w.Write([]byte(openAPIDoc))
}
