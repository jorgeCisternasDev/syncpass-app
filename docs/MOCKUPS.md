# Vistas y mockups — SyncPass v2

Inventario de todas las vistas de la entrega, con su estado real. Las capturas viven en [`assets/`](assets/). La navegación detallada está en [`vistas-navegacion.md`](vistas-navegacion.md).

## 1. Panel web (React)

| Vista | Ruta | Captura | Estado | Qué muestra |
| --- | --- | --- | --- | --- |
| Login | `/login` | — | Implementada | Correo, contraseña y mensaje de error del servidor. |
| Registro | `/registro` | — | Implementada | Nombre, correo y clave; crea Asistente y muestra instrucciones para la app. |
| Dashboard | `/` | `assets/panel-2asistencias.png` | Implementada | Rol activo, asistencias, encuestas, eventos y usuarios. |
| Usuarios | `/usuarios` | — | Implementada | Lista, alta, baja y reactivación; solo Coordinador. |
| Proyectos | `/proyectos` | `assets/panel-proyectos.png` | Implementada | Tabla de proyectos y formulario de creación/edición. |
| Eventos | `/eventos` | — | Implementada | Proyectos, eventos por proyecto, cupos y formulario. |

**Trazabilidad:** las cinco rutas existen en `src/App.tsx` y consumen la API real. El panel no tiene vistas de participante: ese rol vive en la app.

## 2. App Android (Kotlin + Compose)

| Pantalla | Ruta | Captura | Estado | Qué muestra |
| --- | --- | --- | --- | --- |
| Login | `LoginScreen` | — | Implementada | Email, contraseña y modo demo/servidor. |
| Crear cuenta | `RegisterScreen` | — | Implementada | Nombre, correo y clave; rol Asistente; vuelve al login. |
| Mi espacio | `ParticipantHomeScreen` | `assets/participante-home.png` | Implementada | Identidad, QR grande, eventos futuros y participaciones. |
| Inicio | `home` | `assets/home-3-eventos.png` | Implementada | Próximos eventos y accesos a acreditar, encuestas y ajustes. |
| Proyectos descargados | `projects` | `assets/proyectos-3.png` | Implementada | Catálogo en Room con los proyectos y eventos descargados. |
| Acreditar | `accredit` | `assets/acreditar-1de1.png` | Implementada | Acreditación por QR o código, con estado local. |
| Escáner | `scanner/{eventId}` | — | Implementada, no reprobada con cámara física | CameraX + ML Kit; el ingreso manual sí está probado. Bloquea si el evento está lleno. |
| Encuestas | `surveys` | — | Implementada | Encuestas pendientes y respuestas del participante. |
| Ajustes | `settings` | `assets/ajustes-online.png` | Implementada | Sincronizar, actualizar catálogo, ver cola y modo de API. |
| Nuevo/editar evento | `event/new`, `event/{id}/edit` | — | Implementada | Formulario de evento para Coordinador. |
| Detalle de evento | `event/{id}` | — | Implementada | Datos, cupos y acciones. |
| Agregar participante | `event/{id}/participant` | — | Implementada | Alta local y aprovisionamiento en la API. |
| QR del participante | `qr/{participantId}` | — | Implementada | Código para que otro monitor lo escanee. |
| Encuesta de acreditación | `survey/{attendanceId}` | — | Implementada | Satisfacción y utilidad tras acreditar. |

## 3. Lo que está implementado y lo que queda en backlog

| Pieza | Implementado | Backlog declarado |
| --- | --- | --- |
| Panel | Login, dashboard, usuarios, proyectos y eventos con roles | Reportes exportables y analítica histórica. |
| App | Catálogo offline, acreditación, encuestas, sync y ajustes | Reprobación del QR con cámara física en la última publicación. |
| API | CRUD, sync idempotente, cupos, roles, health | API Gateway y Cognito en producción (perfil alternativo listo). |
| Base | PostgreSQL en Supabase con esquema y seed | Versionado de esquema con Flyway y `ddl-auto=validate`. |
| Testing | API 71 pruebas / 73,5%; web 25 / 51%; app 160 unitarias / 96,08% de líneas | Cumplido: cobertura móvil sobre 30%; reporte JaCoCo en `app/build/reports/jacoco`. |

## 4. Cómo se presentan

- **Panel:** se muestra en vivo desde la URL pública; las capturas sirven de respaldo si la red falla.
- **App:** se muestra el APK instalado en el teléfono o emulador; las capturas cubren inicio, proyectos, acreditar y ajustes.
- **Trazabilidad:** cada vista de esta tabla apunta a una ruta real del código; no hay mockups inventados.
