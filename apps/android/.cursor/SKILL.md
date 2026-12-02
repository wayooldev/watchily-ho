---
name: pwa-to-android-port
description: Flujo para portar a la app Android (Kotlin + Compose) una funcionalidad, pantalla o endpoint que ya existe en la web/PWA de Watchily, manteniendo paridad. Úsala siempre que se pida implementar, completar, igualar, auditar o corregir en Android algo que existe en la web, aunque no se mencione la PWA — pantallas (Library, Search, Title detail, Lists, List detail, Settings, Pair TV), llamadas a /api/*, DTOs, auth con Clerk, notificaciones push o comportamiento offline.
---

# Portar una funcionalidad de la web a Android

Destino: `apps/android/.cursor/skills/pwa-to-android-port/SKILL.md`.
Lee primero `apps/android/AGENTS.md`: sus reglas y sus **decisiones abiertas** mandan sobre esta skill.

## 0. Antes de escribir código

1. Encuentra el equivalente web: route handler de `/api/*`, schema Zod y la página/componente que lo usa. Anota qué muestra, qué acciones permite y qué estados cubre (loading, vacío, error).
2. Busca qué existe ya en Android (`:app`, `:core:*`). Extiende lo que hay; no dupliques.
3. Si la tarea toca una decisión abierta de AGENTS.md, detente y pregunta.

## 1. Contrato → `:core:model`

- Fuente de verdad: Zod / OpenAPI (`/api-docs`). Mismos nombres y misma nullability. Un campo opcional en el schema es nullable en Kotlin.
- Usa la librería de serialización que ya usa `:core:model`. No agregues otra.
- Compatibilidad hacia atrás: Android instalado no se actualiza con el backend. Campos nuevos no deben romper clientes viejos, y la deserialización debe tolerar claves desconocidas.
- Si falta un endpoint o el contrato no sirve para Android: no lo parches en el cliente. Describe el cambio de backend que haría falta y detente.

## 2. Red → `:core:network`

- Método nuevo en `WatchilyApi` (Ktor), con auth Bearer por el mecanismo existente.
- Errores como resultado tipado, no excepciones crudas hasta la UI.
- 401: dispara el flujo de re-auth una sola vez. Sin loops de reintento.
- Nunca persistas ni cachees el JWT.

## 3. Estado

- ViewModel con `StateFlow<UiState>` (Loading / Content / Empty / Error), colectado con `collectAsStateWithLifecycle`.
- Cero lógica de red o de negocio en composables.

## 4. UI

- Solo tokens del tema (ver AGENTS.md). Si falta un token, agrégalo al tema; no lo hardcodees en la pantalla.
- Compara contra la pantalla web: contenido, acciones, orden y estados. Anota las diferencias que dejas a propósito.
- Textos en recursos de strings, respetando el locale que ya gestiona la app.
- `@Preview` en claro y oscuro.

## 5. Offline

- Política actual: online-first. Muestra un estado offline claro, nunca un spinner infinito.
- No introduzcas Room ni WorkManager. Si se resuelve la decisión abierta de AGENTS.md sobre fallback de GET, aplícala aquí.

## 6. Push (solo si la tarea lo toca)

Hoy existe un stub local en `/api/push/android`; falta FCM real. Coordina el backend primero (cambio en la web):

1. Registro del token FCM en el backend, y manejo de renovación del token.
2. Envío por FCM desde el backend.
3. Canal de notificaciones (obligatorio con minSdk 26).
4. Permiso `POST_NOTIFICATIONS` en runtime (Android 13+).

## 7. Verificación y reporte

Corre los comandos de AGENTS.md. Al terminar reporta:

- Archivos tocados y endpoints usados.
- Brechas de paridad que quedan (y si son deliberadas).
- Decisiones abiertas que rozaste.
- Fila actualizada de la matriz de paridad (`PLAN-port-paridad.md`).

## Antipatrones

- Inventar campos que no están en Zod/OpenAPI.
- Colores, `TextStyle` o espaciados hardcodeados.
- Dependencias nuevas sin aprobación.
- Declarar "paridad" sin haber comparado con la pantalla web.
- Reportar "compila" sin haber corrido Gradle.
