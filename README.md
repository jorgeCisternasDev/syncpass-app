# SyncPass — Acreditación de talleres sin red

App Android nativa para que el CITT acredite la participación de vecinos en talleres comunitarios, incluso en sedes sin conexión. El registro nace en el teléfono, se sincroniza con la API cuando vuelve la red y el panel consolida la información.

## Stack

- **Android:** Kotlin, Jetpack Compose, MVVM, Room, WorkManager, Retrofit, Hilt, CameraX y ML Kit.
- **API:** Spring Boot 4 / Java 21, JWT, PostgreSQL en Supabase, Docker.
- **Panel:** React 19 + TypeScript + Vite.
- **Despliegue:** Railway (API y panel) + Supabase (PostgreSQL).

## Repositorios

- **App (este repositorio):** https://github.com/jorgeCisternasDev/syncpass-app
- **API:** https://github.com/jorgeCisternasDev/syncpass-api
- **Panel:** https://github.com/jorgeCisternasDev/syncpass-web

## Demo

- **Panel:** https://syncpass-production.up.railway.app/
- **Coordinador:** `coordinador@syncpass.cl` / `Coord.2026`
- **APK release:** https://github.com/jorgeCisternasDev/syncpass-app/releases/tag/v1.3.0

## Arquitectura

El modelo C4 está en [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md):

- **C1:** personas, sistema y límites.
- **C2:** app Android, API Spring Boot, panel React y PostgreSQL en Supabase.
- **C3:** componentes de la API, del panel y de la app; la app sigue MVVM estricto.

La app y el panel **solo hablan HTTPS/JSON con la API**; solo la API habla con la base. En la app, la vista no conoce HTTP ni Room: el ViewModel orquesta y el repositorio decide entre la capa remota y la local.

## Offline-first

- La acreditación se guarda en Room con `sincronizado=0`.
- WorkManager envía el lote a `POST /api/sync/lote`.
- La API aplica idempotencia por `(eventoId, usuarioId)` y cupo con lock.
- Reenviar el mismo lote devuelve `duplicados` y no inserta otra fila.

## Calidad

- **160 pruebas unitarias, 0 fallos.**
- **Cobertura de líneas: 96,08%** (51,83% si se incluye la UI); ramas: 90,36%.
- Reporte: `app/build/reports/jacoco/jacocoTestReport/html/index.html` (se genera con el comando de abajo).

## Cómo construir

Requisitos: JDK 21 y Android SDK.

```powershell
./gradlew assembleDebug
./gradlew testDebugUnitTest jacocoTestReport
```

El release firmado requiere un `keystore.properties` local, que no se versiona. El APK de la demo está en la release `v1.3.0`.

## Documentación

- [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md) — C4 C1/C2/C3.
- [`docs/ALCANCE.md`](docs/ALCANCE.md) — RF, RNF, casos de uso y flujos.
- [`docs/ANEXO-REQUERIMIENTOS.md`](docs/ANEXO-REQUERIMIENTOS.md) — detalle de requisitos.
- [`docs/MOCKUPS.md`](docs/MOCKUPS.md) — vistas y trazabilidad implementado/backlog.
- [`docs/USO-IA.md`](docs/USO-IA.md) — uso estratégico de IA.
- [`docs/EXPOSICION.md`](docs/EXPOSICION.md) — guion narrativo de la defensa.
- [`docs/GUION_IMPRIMIBLE.md`](docs/GUION_IMPRIMIBLE.md) — guion para imprimir y recitar.
- [`docs/DIAGRAMAS.md`](docs/DIAGRAMAS.md) — diagramas de apoyo.
- [`docs/GUION-DEMO.md`](docs/GUION-DEMO.md) — checklist de la demo.
- [`presentacion/SyncPass_Exposicion_2026-12-04.pdf`](presentacion/SyncPass_Exposicion_2026-12-04.pdf) — deck de la defensa.
- [Video de la presentación](https://github.com/jorgeCisternasDev/syncpass-app/releases/download/v1.3.0/SyncPass_Presentacion_2026-12-04.mp4) — presentación grabada con voz (18:06).

## Cumplimiento de la rúbrica

- **Base de datos:** PostgreSQL administrado en Supabase.
- **API REST:** Spring Boot desplegada en Railway (equivalente PaaS a EC2; ver límites).
- **Auth y roles:** JWT con Coordinador, Monitor y Asistente; Cognito queda como alternativa documentada.
- **Android:** Kotlin + Compose; cámara/ML Kit y ubicación como APIs nativas.
- **MVVM:** Model (Datasource/Repository/Remote/Local), View (Components/Screens) y ViewModel.
- **Offline-first:** Room + WorkManager + sincronización idempotente.
- **Documentación:** `/docs` con ARQUITECTURA, ALCANCE, MOCKUPS y USO-IA.
- **Testing:** 160 pruebas y 96,08% de cobertura de líneas.
- **Defensa:** guion de 15-20 minutos y tres respuestas técnicas listas.

## Límites declarados

- La rúbrica pedía AWS EC2; se usó Railway porque AWS Academy estaba cerrado, AWS directo exige tarjeta y la suscripción Azure del Duoc es de solo lectura. La arquitectura no cambió; cambió el proveedor.
- Cognito no está en producción; se usa JWT local.
- El QR con cámara física no se volvió a probar en la última publicación.
- `ddl-auto=update` en demo; no Flyway.

## Autor

Jorge Cisternas — DUOC UC, DAM (DSY1105) y DFS (DSY1104), diciembre de 2026.
