## Context

Settings UI exists with locale store, country, providers, and LocalPush stub. Web has VAPID web push; Android needs FCM. AGENTS: API changes must be additive.

## Goals / Non-Goals

**Goals:** Settings parity; backend push register/send; Android FCM + permission.

**Non-Goals:** iOS push; changing web VAPID flow.

## Decisions

1. Backend first: additive `/api/push/android` (or extend existing) for token register + test send.
2. Android: Firebase messaging dependency only with explicit approval if catalog lacks it — prefer existing stubs first; add FCM when approved.
3. Keep LocalPush test path during migration.

## Push plan (two parts — backend first)

### Part 1 — Backend (additive)
1. Extend `POST /api/push/android` body with optional `fcmToken` (keep `deviceId` + `enabled`).
2. Store token without breaking rows that only have synthetic `android-push/{deviceId}` endpoints.
3. `POST /api/push/test` (or existing) sends via FCM HTTP v1 when token present; no-op/local otherwise.
4. Env: `FIREBASE_SERVICE_ACCOUNT_JSON` (or ADC) — never expose to client.

### Part 2 — Android
1. **Requires AGENTS approval:** add Firebase Cloud Messaging dependency (not in catalog today).
2. Request `POST_NOTIFICATIONS` (API 33+), create channel (exists in `LocalPush`).
3. Obtain FCM token; call register API with `deviceId` + `fcmToken`.
4. Background test notification on real device = acceptance.

Until FCM is approved, keep LocalPush stub + register preference endpoint as today.

## Risks / Trade-offs

- [FCM credentials / Play services] → Document env + Firebase project setup.
- [New dependency] → **Blocked on AGENTS approval** for Firebase BOM (not present today).
