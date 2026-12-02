## Context

Depends on `android-phone-theme-tokens`. Screens already exist with ViewModels + API.

## Goals / Non-Goals

**Goals:** Close functional parity gaps; update PLAN matrix; keep theme tokens.

**Non-Goals:** Offline GET cache (AGENTS abierta #2); Lists orphan screen; FCM.

## Decisions

1. Compare web Library / Search / Title to Android ViewModels.
2. Prefer client-only fixes; API additive only if required.
3. Offline: show localized offline error on network failures (not PWA cache fallback).

## Gap analysis (web vs Android)

| Area | Web | Android | Disposition |
|------|-----|---------|-------------|
| Library lists/create/reorder | yes | yes | OK |
| Library filters (sort/status/type/providers) | yes | yes | OK |
| Library empty/loading/error | yes | yes | OK + offline message |
| Library offline cache | SW network-first | online-only | **Deliberate** (AGENTS #2) |
| Search popular + query | yes | yes | OK + offline message |
| Search type filters | yes | yes | OK |
| Title metadata/scores/actions | yes | yes | OK |
| Watch now deep links | androidUrl + web | Intent VIEW | OK |
| Visual density / chrome | web header | BingelyTopBar | Theme tokens done; micro-layout later |

## Risks / Trade-offs

- [No SW cache] → Documented deliberate until offline decision closes.
