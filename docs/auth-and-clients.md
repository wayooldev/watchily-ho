# Auth y clientes — estrategia Watchily

Documento de decisión. Web: Vite + Clerk React. API: Go en Hetzner. Clientes nativos: Android phone primero, luego Android TV, luego JS TV.

## Stack backend (actual)

| Capa | Destino |
|------|---------|
| Auth | **Clerk** (JWT Bearer + webhook `user.created`) |
| Postgres | **VPS** `shared-postgres` DB `watchily` (Neon quedó como backup/rollback) |
| API | **Go** en `https://api.watchily.wayool.com` |
| Jobs | Go worker + Redis (`watchily-redis`) |
| Frontend | **Vite + Bun 1.5.0** en Vercel (`https://watchily.wayool.com`), rewrite `/api` → Go |

No Expo. No Neon Auth. Secrets (`CLERK_SECRET_KEY`, webhook, provider keys, `DATABASE_URL`) viven en el VPS, no en el frontend Vercel.

## Auth por superficie

| Superficie | UI Auth | Cómo autentica |
|------------|---------|----------------|
| **Web** | Clerk React (`<SignIn />` / `SignInButton`) | Browser session → Bearer to Go `/api` |
| **Android mobile** (`apps/android`) | Clerk Android SDK | `Session.fetchToken()` → `Authorization: Bearer` |
| **Android TV** | **Custom** + D-pad | Pairing + Clerk Sign-in Tokens |
| **JS TV / webOS** | **Custom** | Mismo pairing + tokens (`/tv` Vite entry) |

### API contract for native clients

- Public site: `https://watchily.wayool.com`
- API host: `https://api.watchily.wayool.com` (also via site `/api/*` rewrite)
- Authenticated calls: `Authorization: Bearer <Clerk session JWT>`
- Server: Go verifies JWKS from Clerk issuer; pairing at `/api/auth/pair/*`
- Webhook: `POST https://api.watchily.wayool.com/api/webhooks/clerk` (Svix signing secret on VPS)

### Android phone (`apps/android`)

- `applicationId`: `com.watchily.android`
- Modules: `:app`, `:core:network`, `:core:auth` (`TokenProvider`), `:core:model`
- Navigation: Library home + bottom nav; pair claim from Settings
- Watch now: prefers `androidUrl` / `android_url` from sources, else HTTPS URL
- Docs: `apps/android/README.md`

### Android TV handoff

Reuse `:core:network`, `:core:auth`, `:core:model` from `apps/android`. Claim pairing on phone/web only; TV displays code + exchange. See change `android-tv-native` and `.cursor\rules\android-tv-native.mdc`.

### Testing (web login / sesión)

| Capa | Cómo |
|------|------|
| Go unit | `go test ./...` en `apps/api` |
| Frontend unit | `bun test` en `apps/web` |
| Frontend typecheck / lint / format | `bun check` / `bun lint` / `bun fmt` en `apps/web` |
| E2E | Playwright against Vite + Go (Clerk test user) |
| Credenciales | `.env.test` (gitignored) |

## Orden de trabajo

```
1. migrate-next-to-go-vite          (web/API cutover) ← in progress / shipping
2. android-mobile-native            (apps/android)
3. android-tv-native
4. JS TV / webOS polish
```

## Legado

- Next.js / Inngest / Upstash / Neon runtime path: being removed after cutover smoke.
- `apps/mobile` (Expo) **removed**. Do not restore Expo/EAS/`EXPO_PUBLIC_*`.
- Regla: `.cursor/rules/native-clients-only.mdc`.
