# Alcance — SyncPass v2

Documento de levantamiento funcional para la entrega de DAM (DSY1105) y DFS (DSY1104). Resume requisitos, casos de uso y flujos; el detalle línea a línea vive en [`requisitos.md`](requisitos.md) y [`casos-de-uso.md`](casos-de-uso.md).

## 1. Alcance del sistema

SyncPass acredita la participación de vecinos en talleres comunitarios del CITT. El sistema tiene cuatro piezas: **app Android** para acreditar sin red, **API Spring Boot** que aplica las reglas, **panel web React** para coordinar y **PostgreSQL** como fuente de verdad. Quedan fuera pagos, correo real, notificaciones push y una app separada para participantes.

## 2. Requisitos funcionales

| ID | Requisito | Estado |
| --- | --- | --- |
| RF-01 | Login con email y contraseña; devuelve access, id y refresh token | Implementado |
| RF-02 | Refresh y logout; en Cognito el logout ejecuta `GlobalSignOut` | Implementado |
| RF-03 | Listar usuarios y permitir alta, baja y eliminación solo a Coordinador | Implementado |
| RF-04 | Listar proyectos para cualquier usuario autenticado | Implementado |
| RF-05 | Crear y actualizar proyectos solo a Coordinador | Implementado |
| RF-06 | Eliminar proyectos sin eventos; con eventos responde `409` | Implementado |
| RF-07 | Listar los eventos de un proyecto para cualquier autenticado | Implementado |
| RF-08 | Crear y actualizar eventos solo a Coordinador, con fecha y cupos validados | Implementado |
| RF-09 | Eliminar eventos solo a Coordinador | Implementado |
| RF-10 | Recibir un lote de asistencias y encuestas sin duplicar filas | Implementado |
| RF-11 | Idempotencia por `eventoId + usuarioId`; el UUID no participa de la clave | Implementado |
| RF-12 | Persistir `INSCRITO`/`PRESENTE`; sin estado asumir `PRESENTE` | Implementado |
| RF-13 | Exigir presencia antes de aceptar una encuesta (`409 SIN_PRESENCIA`) | Implementado |
| RF-14 | Controlar cupos por filas de asistencia y permitir la transición | Implementado |
| RF-15 | Aprovisionar participantes con UUID como `Asistente` | Implementado |
| RF-16 | Descargar proyectos y eventos a Room con upsert por `remoteId` | Implementado |
| RF-17 | Programar sync con WorkManager: único y periódico cada 15 min | Implementado |
| RF-18 | Marcar rechazos `4xx` y permitir descartarlos sin bucle de reintento | Implementado |
| RF-19 | Exponer totales de usuarios, eventos, asistencias y encuestas | Implementado |
| RF-20 | Exponer `/api/health` sin autenticación | Implementado |
| RF-21 | Rutas del panel: login, dashboard, usuarios, proyectos y eventos | Implementado |
| RF-22 | Ocultar acciones de escritura a Monitor/Asistente; el backend igual responde `403` | Implementado |
| RF-23 | Autorregistro público de Asistente con nombre, correo y clave; rol fijo Asistente | Implementado |
| RF-24 | Home del Asistente con QR de identidad, datos, eventos futuros y participaciones | Implementado |
| RF-25 | Aviso de cupo lleno antes de escanear; la API rechaza la asistencia si no hay silla | Implementado |

## 3. Requisitos no funcionales

| ID | Categoría | Criterio |
| --- | --- | --- |
| RNF-01 | Seguridad | Todo endpoint privado exige `Bearer` y un rol reconocido |
| RNF-02 | Seguridad | Contraseñas con BCrypt; secretos por variables de entorno |
| RNF-03 | Entorno | Perfil local con H2 en memoria y auth local |
| RNF-04 | Entorno | Perfil `postgres` con URL, usuario y contraseña por variables |
| RNF-05 | Entorno | Perfil `cognito` con issuer, pool, client y región por variables |
| RNF-06 | Seguridad | No se versionan credenciales; `.env.example` solo tiene valores ficticios |
| RNF-07 | Contrato | Login, sync, proyectos y eventos responden DTO planos |
| RNF-08 | Calidad | Validación explícita y errores centralizados en `GlobalExceptionHandler` |
| RNF-09 | Calidad | App, API y web compilan y ejecutan sus pruebas |
| RNF-10 | Datos | Usuarios, participantes, proyectos y eventos de ejemplo son ficticios |
| RNF-11 | Sincronización | El lote es atómico: si un ítem se rechaza, no se aplica ninguno |
| RNF-12 | Sincronización | `4xx` de negocio no se reintenta; `5xx`/red reintentan con backoff |
| RNF-13 | Privacidad | La app no envía el correo del participante; el backend usa uno sintético |

## 4. Casos de uso

| ID | Caso | Actor principal |
| --- | --- | --- |
| CU-01 | Iniciar sesión | Coordinador, Monitor, Asistente |
| CU-02 | Administrar usuarios | Coordinador |
| CU-03 | Mantener proyectos | Coordinador |
| CU-04 | Mantener eventos | Coordinador |
| CU-05 | Consultar catálogo en la app | Monitor |
| CU-06 | Aprovisionar participante | Monitor |
| CU-07 | Acreditar participación sin red | Monitor |
| CU-08 | Sincronizar el lote offline | Monitor |
| CU-09 | Inscripción que pasa a presente | Monitor |
| CU-10 | Control de cupos | Monitor |
| CU-11 | Responder encuesta | Asistente |
| CU-12 | Descartar un rechazo | Monitor |
| CU-13 | Ver dashboard e indicadores | Coordinador |
| CU-14 | Navegar según el rol | Todos |
| CU-15 | Autorregistrarse como Asistente | Vecino |
| CU-16 | Mostrar el QR de identidad y ver el cupo del evento | Asistente |

El detalle de flujo, excepciones y pruebas de cada caso está en [`casos-de-uso.md`](casos-de-uso.md).

## 5. Flujos principales

1. **Login y rol:** el panel o la app envían email y contraseña; la API devuelve un JWT con `roles`; cada endpoint exige `@PreAuthorize`; el guard del panel solo oculta UI.
2. **Crear proyecto y evento:** el Coordinador completa el formulario; la API valida fechas, cupos y estado; el evento queda disponible para que la app lo descargue.
3. **Catálogo offline:** la app pide `/api/proyectos` y sus eventos; guarda en Room con `remoteId`; si no hay red, muestra lo último descargado.
4. **Acreditar y sincronizar:** el Monitor escanea el QR o ingresa el código; la asistencia se guarda en Room con `sincronizado=0`; WorkManager envía el lote a `POST /api/sync/lote`; la API aplica cupo, idempotencia y transacción; el panel actualiza el dashboard.
5. **Encuesta y cierre:** el Asistente responde satisfacción y utilidad; la encuesta viaja en el mismo lote; la API exige presencia previa; el dashboard suma la encuesta y el Monitor ve la cola en cero.
6. **Autorregistro y QR de identidad:** el vecino crea su cuenta desde la app o el portal (nombre, correo, clave); la API la crea como Asistente y le devuelve sesión; la app muestra su QR `SYNCPASS:ID:<uuid>`, sus datos, eventos futuros y participaciones. El monitor escanea ese QR; la app verifica cupo antes de acreditar y el lote envía `usuarioUuid`; la API atribuye la asistencia y actualiza el panel.

## 6. Fuera de alcance

- Pagos, boletas o donaciones.
- Correo electrónico real y notificaciones push.
- App separada para el participante final.
- Reportes exportables y analítica histórica.
- Autenticación con Cognito en producción: queda como perfil alternativo.

## 7. Criterios de aceptación de la entrega

- La URL pública responde `/api/health` con `status=UP`.
- El panel permite login, dashboard, usuarios, proyectos y eventos según rol.
- La app descarga el catálogo, acredita sin red y sincroniza sin duplicar.
- Reenviar el mismo lote devuelve `duplicados` y no cambia los totales.
- La base es PostgreSQL en Supabase y sobrevive a un reinicio del contenedor.
- La documentación Markdown y el C4 reflejan la implementación real.
