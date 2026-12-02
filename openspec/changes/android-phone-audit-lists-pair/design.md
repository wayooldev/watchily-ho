## Context

Audit-only change. Android already has ListsScreen, ListDetailScreen, PairClaimScreen; web has lists routes and TV pairing claim flow.

## Goals / Non-Goals

**Goals:** Fill matrix; list endpoints; propose follow-up tasks.

**Non-Goals:** Implement fixes (belongs in a later change / Bloque B–D).

## Decisions

1. Document findings here and in PLAN matrix.
2. Pair TV on phone = claim code for TV session (not TV UI).

## Audit results

### Lists (`ListsScreen` + `ListsViewModel`)

| Item | Status |
|------|--------|
| Endpoints | `GET /api/lists`, `POST /api/lists` (create) |
| Features present | List names + item counts; create list; open list detail callback |
| Gaps vs web / Library | **Not in NavHost** — Library owns the primary lists UX (reorder, filters, sections). Standalone Lists screen is orphaned. Hardcoded EN strings (“Lists”, “New list”). No loading/empty/error UI polish. No delete/rename list. |
| Follow-up | Either wire into nav or delete as dead code; prefer Library as source of truth. Add i18n + loading/empty. |

### List detail (`ListDetailScreen` + `ListDetailViewModel`)

| Item | Status |
|------|--------|
| Endpoints | `GET /api/lists/{id}/items`, reorder items, remove item, watch statuses |
| Features present | Grid of posters, drag reorder, remove, open title, back |
| Gaps vs web | Missing rich list header/actions from web (share, edit name). No offline. Strings mostly via resources. Loading/empty present. |
| Follow-up | Rename list, confirm remove, parity with web list page chrome if still required after Library “see all”. |

### Pair TV (`PairClaimScreen` + `PairClaimViewModel`)

| Item | Status |
|------|--------|
| Endpoints | `POST /api/auth/pair/claim` via `api.claimPairCode` |
| Features present | Enter code, claim, success/error message; reachable from Settings |
| Gaps vs web | Hardcoded EN copy. No deep-link/`watchily://pair` handling. No QR. Does not run start/status/exchange (those are TV-side). |
| Follow-up | i18n; optional paste/deep-link; success UX polish. Functional core is OK for v1. |

## Risks / Trade-offs

- Treating Library as the lists home means ListsScreen may be deleted later — document before deleting.
