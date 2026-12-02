# Plan — paridad Android phone (borrador para revisión)

Destino: `apps/android/PLAN-port-paridad.md`. Estado de cada pantalla = lo que dijo el dueño; "?" = no se sabe.

## Cambios que propongo al orden actual (para criticar)

1. **El tema va primero, no al final.** El orden actual deja "pulido UX" al último, pero la app ya se ve mal. Si se siguen construyendo pantallas sobre el tema por defecto, el pulido final es reescribir todo. Por eso el bloque A es nuevo.
2. **"Paridad" necesita una matriz.** Sin una lista pantalla por pantalla contra la web no se puede afirmar paridad. Abajo hay un esqueleto.
3. **Lists, List detail y Pair TV no aparecen en ningún bloque.** Existen como pantallas, pero no se sabe si están terminadas. El bloque C las audita.
4. **Offline:** la meta es paridad y la PWA tiene fallback de GET en caché. Android online-only es una brecha, y hay que decidirla (decisión abierta 2 en AGENTS.md), no heredarla por omisión.
5. **Compatibilidad hacia atrás:** a diferencia de la PWA, los clientes Android instalados quedan atrás del backend. Cada cambio de API del plan debe ser aditivo.

## Matriz de paridad

| Pantalla Android | Estado | Equivalente web | Brechas |
|---|---|---|---|
| Welcome / Auth | hecho | `/` + Clerk | Tema aplicado (Bloque A). Clerk AuthView + Google. |
| Library | casi→OK func | Library home | Filtros/reorder/empty OK; msg offline; **sin** cache SW (deliberado AGENTS #2). |
| Search | casi→OK func | `/search` | Popular + query + filtros; msg offline. |
| Title detail (+ Watch now) | casi→OK func | `/title/[id]` | Actions + Watch now intents; msg offline al fallar load. |
| Lists | auditado | `/lists` | Pantalla huérfana (Library es la UX real). Sin nav; strings EN; sin loading. Ver change `android-phone-audit-lists-pair`. |
| List detail | auditado | list detail web | Grid + reorder + remove OK. Falta rename/share vs web. |
| Settings (locale, providers, push) | pendiente | `/settings` | Locale/country/providers UI existe; push = stub local. Bloque D. |
| Pair TV | auditado | pair claim web | Claim `POST /api/auth/pair/claim` OK. Strings EN; sin deep link. |

**OpenSpec changes:** A=`android-phone-theme-tokens` (done) · B=`android-phone-parity-library-search-title` · C=`android-phone-audit-lists-pair` · D=`android-phone-settings-push` · E=`android-phone-play-publish`.

## Bloque A — Tema y tokens (nuevo)

**Objetivo:** que la app Android use la identidad visual de la web a través del tema, antes de tocar más pantallas.
**Entradas:** `<RUTA tailwind.config / globals.css de la web>`; una captura de cada pantalla en Android (`adb exec-out screencap -p > screen.png`) y de su equivalente en la PWA.
**Tareas:**
- Extraer de la web colores (claro/oscuro), tipografía, radios y espaciado, y portarlos a `ui/theme/` (`Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt`) más un objeto de spacing.
- Cerrar la decisión de dynamic color (decisión abierta 3).
- Revisar edge-to-edge e insets (skill `edge-to-edge`).
- Reemplazar valores hardcodeados en las pantallas existentes por tokens.

**Aceptación:** cero `Color(0x…)`, `TextStyle(...)` o espaciados literales fuera de `ui/theme/`; previews claro/oscuro; build, lint y tests en verde.
**No hacer:** rediseñar pantallas ni cambiar su estructura; solo tema y tokens.

**Prompt:**
> Lee `AGENTS.md`. Tarea: Bloque A (tema y tokens). Primero entrégame un plan (sin código): tabla de tokens de la web → tokens de Material 3, lista de archivos a tocar y lista de valores hardcodeados encontrados en `:app` con archivo y línea. Espera mi aprobación antes de editar.

## Bloque B — Library, Search, Title detail (+ Watch now)

**Objetivo:** cerrar lo que está "casi", con el tema ya aplicado.
**Tareas:** usar la skill `pwa-to-android-port` por pantalla; completar acciones, estados y brechas; actualizar la matriz.
**Aceptación:** cada pantalla tiene su fila de la matriz sin brechas no deliberadas; verificación de AGENTS.md en verde.

**Prompt:**
> Lee `AGENTS.md` y usa `pwa-to-android-port`. Tarea: Bloque B. Para cada pantalla (Library, Search, Title detail) compara con su equivalente web y devuélveme primero la lista de brechas. No implementes hasta que apruebe.

## Bloque C — Auditoría de Lists, List detail y Pair TV

**Objetivo:** saber en qué estado real están antes de decidir si hay trabajo.
**Tareas:** comparar con la web, llenar la matriz y proponer tareas por brecha.
**Aceptación:** matriz completa para las tres pantallas.

**Prompt:**
> Lee `AGENTS.md` y usa `pwa-to-android-port`. Tarea: Bloque C, solo auditoría. Para Lists, List detail y Pair TV: qué existe, qué falta frente a la web, y qué endpoints usa cada una. No modifiques código.

## Bloque D — Settings, locale, providers, push

**Objetivo:** completar Settings y push real.
**Tareas:**
- Settings / locale / providers (misma skill).
- Push: primero backend (registro de token y envío FCM, cambio en la web y aditivo), luego Android (canal, permiso `POST_NOTIFICATIONS`, token). Ver sección 6 de la skill.

**Aceptación:** notificación de prueba recibida en un dispositivo real, con la app en segundo plano.

**Prompt:**
> Lee `AGENTS.md` y usa `pwa-to-android-port`. Tarea: Bloque D. Empieza por Settings. Para push, entrégame primero un plan separado en dos partes (backend web y Android) y espera aprobación; el backend va antes.

## Bloque E — Publicar

**Tareas:** tests y lint limpios; análisis de R8 (skill `r8-analyzer`); firma; ficha de Play.
**Verificar (no lo asumo):** los requisitos vigentes de Play Console para tu tipo de cuenta de desarrollador. Para cuentas personales nuevas ha existido un requisito de prueba cerrada con un mínimo de testers durante un periodo antes de producción; confirma si te aplica y cuánto tiempo agrega al calendario.

**Prompt:**
> Lee `AGENTS.md`. Tarea: Bloque E. Entrégame un checklist de publicación para este proyecto (R8, firma, ficha, pruebas) con lo que ya está hecho y lo que falta. Sin cambios de código todavía.
