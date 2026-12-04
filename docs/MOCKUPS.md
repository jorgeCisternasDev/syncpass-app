# Vistas y mockups — SyncPass v2

Inventario de las vistas de la entrega, con su estado real y su trazabilidad al código. Las capturas viven en [`assets/`](assets/); la navegación web está en [`vistas-navegacion.md`](vistas-navegacion.md).

## 1. Panel web (React 19 + TypeScript + Mantine)

| Vista | Ruta | Fuente | Estado | Qué muestra |
| --- | --- | --- | --- | --- |
| Login | `/login` | `src/pages/Login.tsx` | Implementada | Correo, contraseña y error del servidor. |
| Registro | `/registro` | `src/pages/Registro.tsx` | Implementada | Nombre, correo y clave; crea Asistente. |
| Dashboard | `/` | `src/pages/Dashboard.tsx` | Implementada | Rol, asistencias, encuestas, eventos y usuarios. |
| Usuarios | `/usuarios` | `src/pages/Usuarios.tsx` | Implementada | Lista, alta, baja y reactivación; Coordinador. |
| Proyectos | `/proyectos` | `src/pages/Proyectos.tsx` | Implementada | Tabla y formulario; escritura Coordinador. |
| Eventos | `/eventos` | `src/pages/Eventos.tsx` | Implementada | Proyectos, eventos, cupos y formulario. |

**Trazabilidad:** las seis vistas usan `src/app/App.tsx` (wouter + Guard), `src/ui/*` (Atomic Design + Mantine) y `src/data/api.ts` (request tipado). Tests: 25/25.

## 2. App Android (Kotlin + Compose)

```mermaid
flowchart LR
    login[Login] --> home[Home]
    login --> registro[Registro]
    home --> proyecto[Proyecto detalle]
    proyecto --> evento[Evento detalle]
    evento --> encuesta[Encuesta]
    home --> perfil[Perfil / QR]
    proyecto --> proyectoForm[Proyecto form]
    evento --> eventoForm[Evento form]
```

| Pantalla | Ruta | Fuente | Estado | Qué muestra |
| --- | --- | --- | --- | --- |
| Login | inicio | `ui/screens/login/LoginScreen.kt` | Implementada | Email, contraseña y modo de API. |
| Registro | `registro` | `ui/screens/registro/RegistroScreen.kt` | Implementada | Nombre, correo y clave; rol Asistente. |
| Home | `home` | `ui/screens/home/HomeScreen.kt` | Implementada | Proyectos y eventos; estado de sync. |
| Proyecto detalle | `proyecto/{id}` | `ui/screens/proyecto/ProyectoDetalleScreen.kt` | Implementada | Datos y eventos del proyecto. |
| Proyecto form | `proyecto-form/{id}` | `ui/screens/proyecto/ProyectoFormScreen.kt` | Implementada | Alta/edición; Coordinador. |
| Evento detalle | `evento/{id}` | `ui/screens/evento/EventoDetalleScreen.kt` | Implementada | Datos, cupos y acciones. |
| Evento form | `evento-form/{proyectoId}/{eventoId}` | `ui/screens/evento/EventoFormScreen.kt` | Implementada | Alta/edición; Coordinador. |
| Perfil / QR | `perfil` | `ui/screens/perfil/PerfilScreen.kt` | Implementada | Identidad, QR y participaciones. |
| Encuesta | `encuesta/{id}` | `ui/screens/encuesta/EncuestaScreen.kt` | Implementada | Satisfacción y utilidad tras acreditar. |

**Trazabilidad:** 9/9 pantallas implementadas, 160 tests unitarios y capturas de las pantallas principales en `assets/`. La app instalada en el teléfono es la fuente final; el APK es la evidencia.

## 3. Implementado vs backlog

| Pieza | Implementado | Backlog declarado |
| --- | --- | --- |
| Panel | 6 vistas con roles, Mantine y Atomic Design; 25 tests | Reportes exportables y analítica histórica. |
| App | 9 pantallas, Room, WorkManager, GPS, cámara y 160 tests | Revalidar el QR con cámara física en la última publicación; push; recuperación de clave; exportables. |
| API | CRUD, sync idempotente, cupos, roles, health; 71 tests | Gateway real; Cognito perfil alternativo; Flyway en el esquema. |
| Base | PostgreSQL Supabase con 6 tablas y 19 filas | Versionado con Flyway y `ddl-auto=validate` estricto. |
| Testing | 71 API · 25 web · 83 app | Pruebas instrumentadas en dispositivo (Robolectric corre en JVM). |

## 4. Cómo se presentan

- **Panel:** se muestra en vivo desde la URL pública; las capturas son respaldo si falla la red.
- **App:** se muestra el APK instalado en el teléfono; las capturas cubren las pantallas principales y el resto se recorre en vivo.
- **Mockups:** este documento es el inventario; cada fila apunta a la pantalla y a su fuente.