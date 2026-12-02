# AGENTS.md — apps/android (Watchily Android)

> Contexto siempre activo. Destino: `apps/android/AGENTS.md`.
> - Lo que está bajo **Hechos** lo confirmó el dueño del proyecto.
> - Lo marcado **[PROPUESTA]** NO está decidido: no lo trates como regla.
> - Lo marcado **[ABIERTA]** es una decisión pendiente: no la tomes por tu cuenta, pregunta.
> - Lo no negociable vive aquí. Los workflows viven en `.cursor/skills/`.

## Hechos

- App Android nativa de Watchily, en el monorepo `watchily-ho` (`apps/android`).
- Meta: **paridad con la PWA en teléfono**, no un MVP recortado. Orden de plataformas: web API → **Android phone (esta app)** → Android TV → JS TV.
- Stack: Kotlin 2.3, AGP 8.9, minSdk 26, compileSdk/targetSdk 36.
- UI: Jetpack Compose + Material 3, Navigation Compose 2.8, Coil, Clerk Android UI (`AuthView`). Sin XML de pantallas (solo themes/recursos).
- Estado: ViewModel + `StateFlow`, colectado con `collectAsStateWithLifecycle`.
- Red: Ktor (`WatchilyApi`). Persistencia: prefs (locale, collapsed) + **library snapshot JSON** (last-good meta por user+país) + Coil disk cache de posters. DI: `AppContainer` manual.
- Módulos: `:app`, `:core:auth`, `:core:network`, `:core:model`.
- Backend: API routes de Next.js en `https://watchily.wayool.com/api/*` (Clerk + Neon + Drizzle). Contrato: schemas Zod + OpenAPI en `/api-docs`. Los tipos Kotlin de `:core:model` se escriben a mano (sin codegen).
- Auth: Android envía `Authorization: Bearer <JWT de Clerk>`; el backend lo valida con el mismo `auth()` que usa la web con cookies.
- Offline en la PWA: service worker con shell + assets + posters, GET de API network-first con fallback a caché, página `/offline`, Web Push (VAPID). No hay sync de escritura offline.
- Android library cache (producto): network-first + **last-good snapshot** sin Room (`LibrarySnapshotStore`). Meta/posters se pintan al instante; `sources` se revalidan con enrich (TTL 6h / strip on online paint). Sign-out borra snapshots del user. Coil: disk cache ~250MB (`WatchilyImageLoader`). Sin WorkManager. Push: stub `/api/push/android`; FCM real pendiente.
- Pagos: la app no cobra. "Subscription" = oferta de streaming. Play Billing no aplica hoy.

## Reglas no negociables

### Contrato y backend
- Android consume las mismas `/api/*` que la PWA. No crear endpoints solo-Android sin aprobación (única excepción prevista: push).
- Fuente de verdad del contrato: Zod / OpenAPI (`/api-docs`). Antes de crear o cambiar un DTO en `:core:model`, léelo y compáralo. No inventes campos.
- **Compatibilidad hacia atrás:** las versiones de Android ya instaladas no se actualizan junto con el backend. Un cambio de API que rompa clientes viejos no es aceptable. La deserialización debe tolerar claves desconocidas (verifica la config actual).
- Si el contrato no alcanza para Android, detente y propón el cambio de backend. No lo parches en el cliente.

### Auth
- Los tokens de sesión de Clerk son de vida corta: no los persistas ni los cachees. Pídelos a Clerk en cada request (confirma el API exacto con la skill `clerk-android`).
- Espera `Clerk.isInitialized` antes de asumir un estado autenticado/no autenticado.
- Welcome/home: formulario custom (Google + email/password) para paridad con el `<SignIn />` de la PWA — `AuthView` de Clerk Android muestra un start screen distinto (“Continue to…”) y no sirve para esa paridad.
- Resto: `UserButton` de `clerk-android-ui`. No inventes otro protocolo de auth; usa `Clerk.auth` (password / OAuth / ticket).

### Arquitectura
- No agregues dependencias nuevas (Hilt, Koin, Room, Retrofit, Navigation 3, etc.) sin aprobación explícita. Hilt aparece en el version catalog pero está **diferido**: no lo uses.
- Sin lógica de red ni de negocio dentro de composables. ViewModel expone `StateFlow<UiState>` (Loading / Content / Empty / Error).
- Navegación: Navigation Compose 2.8. No migres a Nav3 ni mezcles ambas.

### UI y diseño
- Solo tokens: `MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes` y el objeto de spacing del tema. Prohibido `Color(0x…)`, `TextStyle(...)`, `fontSize` y espaciados literales fuera de `ui/theme/`.
- Los tokens salen de la web (`<RUTA: tailwind.config / globals.css de la web>`), no se inventan.
- Cada pantalla cubre loading, vacío, error y offline, y trae `@Preview` en claro y oscuro.
- targetSdk 36: respeta edge-to-edge e insets (skill `edge-to-edge`).

## Verificación (obligatoria tras cada cambio)

Windows / PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat lintDebug
.\gradlew.bat testDebugUnitTest
```

- Si hay detekt o ktlint configurado, córrelo también.
- No digas "listo" ni "compila" sin haber corrido esto. Si falla, arréglalo y vuelve a correrlo antes de reportar.

## Decisiones abiertas — no decidir sin confirmar

1. **[ABIERTA] Navigation 3** vs Navigation Compose 2.8 (hoy: Nav2).
2. **Paridad offline (decidida):** last-good GET para library meta/posters **sin Room** (`LibrarySnapshotStore` + Coil). Availability siempre revalidada online. Room / sync de escritura offline: fuera de alcance v1.
3. **[ABIERTA] Dynamic color** sí/no (si es sí, pisa los colores de marca en Android 12+).
4. **[ABIERTA] Modelos:** DTOs manuales vs generarlos desde el OpenAPI (solo modelos, no cliente).
5. **[ABIERTA] Hilt:** eliminarlo del catalog o adoptarlo.
6. **[PROPUESTA] Android TV:** lo reutilizable (repositorios, modelos, ViewModels sin UI de teléfono) vive en `:core:*`; `:app` es solo UI de teléfono.

## Skills relevantes

`pwa-to-android-port` (portar una feature de la web), `clerk-android` (auth), `edge-to-edge` y `r8-analyzer` (Google), y una skill de diseño M3 si se adopta.
