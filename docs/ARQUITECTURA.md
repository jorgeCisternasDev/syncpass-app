# Arquitectura C4 de SyncPass

Documento para la entrega de DAM (DSY1105) y DFS (DSY1104). Sigue el modelo C4 que pidió el profesor: **C1 contexto**, **C2 contenedores** y **C3 componentes** por aplicación. Los diagramas están en Mermaid para que se rendericen dentro del repositorio, sin depender de una herramienta externa.

## C1 — Contexto

```mermaid
flowchart LR
    persona[Persona que organiza o asiste a un taller]
    sistema[Sistema SyncPass]
    correo[Correo o mensajería<br/>fuera de alcance]
    identidad[Identidad opcional<br/>AWS Cognito]

    persona -->|usa el panel o la app| sistema
    sistema -.->|notificaciones futuras| correo
    sistema -.->|login opcional| identidad
```

El sistema resuelve un caso acotado: organizar proyectos y talleres, acreditar participantes y recoger encuestas. No incluye pagos, correo real ni una app de participantes separada.

## C2 — Contenedores

```mermaid
flowchart TB
    usuario[Usuario<br/>navegador o teléfono]

    subgraph syncpass[Sistema SyncPass]
        web[Panel web<br/>React 19 + TypeScript + Vite]
        app[App Android<br/>Kotlin + Compose + MVVM]
        api[API REST<br/>Spring Boot 4 / Java 21]
        db[(PostgreSQL<br/>Supabase)]
    end

    cognito[Amazon Cognito<br/>opcional]

    usuario -->|HTTPS| web
    usuario -->|HTTPS| app
    web -->|JSON /api<br/>JWT Bearer| api
    app -->|JSON /api<br/>JWT Bearer| api
    api -->|JPA / JDBC| db
    api -.->|solo perfil cognito| cognito
```

| Contenedor | Responsabilidad | Dónde vive |
| --- | --- | --- |
| Panel web | Login, dashboard, usuarios, proyectos y eventos. No habla con la base: solo con la API. | Servido por el mismo Spring Boot en `/`; fuente en `syncpass-web`. |
| App Android | Login, catálogo offline, acreditación por QR o código, encuestas y sincronización. Room es la fuente local; Retrofit es la única capa que conoce HTTP. | APK firmado; fuente en `syncpass-app`. |
| API | Autenticación, roles, reglas de negocio, idempotencia y persistencia. Es el único que toca PostgreSQL. | Railway; fuente en `syncpass-api`. |
| Base de datos | Proyectos, eventos, usuarios, asistencias y encuestas. | PostgreSQL administrado por **Supabase** (proyecto `syncpass`, región `us-west-2`). |

### Decisión de infraestructura (2026-11-29)

| Pieza | Elección | Motivo |
| --- | --- | --- |
| API + panel | **Railway**, contenedor Docker con usuario no root | El `Dockerfile` compila la API y clona/compila el panel; Railway solo ejecuta la imagen. |
| Base de datos | **Supabase PostgreSQL** | Plan gratuito sin tarjeta; respaldo administrado, SSL y pooler IPv4. |
| EC2 | **No se usó** | El laboratorio AWS Academy está cerrado; AWS directo exige tarjeta; la suscripción Azure del Duoc es de solo lectura. |
| Alternativa | Cualquier VM con Docker (EC2, Azure, DigitalOcean) | Cambiando `DATABASE_URL`, `DATABASE_USER` y `DATABASE_PASSWORD` el mismo artefacto corre en otra parte; no hay código atado a Railway. |

La forma del C2 se mantiene: **clientes → API → PostgreSQL**. El proveedor de la API es reemplazable; la base es un PostgreSQL estándar. API Gateway y Cognito quedan como piezas opcionales del diseño, no como dependencias de la demo.

## C3 — Componentes de la API

```mermaid
flowchart LR
    cliente[Panel web o app] -->|HTTPS + JWT| seguridad[SecurityFilterChain<br/>JWT + roles]
    seguridad --> auth[AuthController]
    seguridad --> usuarios[UsuarioController]
    seguridad --> proyectos[ProyectoController]
    seguridad --> eventos[EventoController]
    seguridad --> participantes[ParticipanteController]
    seguridad --> dashboard[DashboardController]
    seguridad --> health[HealthController]
    seguridad --> sync[SyncController]

    auth --> authService[AuthService]
    usuarios --> authService
    proyectos --> proyectoService[ProyectoService]
    eventos --> eventoService[EventoService]
    participantes --> participanteService[ParticipanteService]
    sync --> loteService[LoteService]

    authService --> usuarioRepo[UsuarioRepository]
    proyectoService --> proyectoRepo[ProyectoRepository]
    eventoService --> eventoRepo[EventoRepository]
    loteService --> asistenciaRepo[AsistenciaRepository]
    loteService --> encuestaRepo[EncuestaRepository]
    loteService --> eventoRepo

    dashboard --> usuarioRepo
    dashboard --> eventoRepo
    dashboard --> asistenciaRepo
    dashboard --> encuestaRepo
    health --> config[Configuracion de auth]

    usuarioRepo --> jpa[JPA / Hibernate]
    proyectoRepo --> jpa
    eventoRepo --> jpa
    asistenciaRepo --> jpa
    encuestaRepo --> jpa
    jpa --> db[(PostgreSQL)]
```

**Recorrido de un botón:** un controlador recibe el DTO y valida; el servicio aplica la regla (rol, cupo, estado, idempotencia); el repositorio consulta o escribe; Hibernate traduce a SQL; PostgreSQL guarda. La respuesta vuelve por el mismo camino.

`DataSeeder` y `EventoSeeder` son componentes de arranque: siembran usuarios y catálogo de demo cuando la base está vacía. No participan de una petición normal, por eso no aparecen en el flujo del controlador.

Reglas que el profesor puede preguntar:

- El rol no lo decide el front: viaja en el JWT y se exige con `@PreAuthorize`.
- `POST /api/sync/lote` es idempotente por `(eventoId, usuarioId)`; reenviar no duplica.
- La transacción del lote es atómica: si una fila se rechaza, no se aplica ninguna.
- La API no expone la base: solo los repositorios la conocen.

## C3 — Componentes del panel web

```mermaid
flowchart LR
    router[App.tsx<br/>wouter] --> login[Login]
    router --> dashboard[Dashboard]
    router --> usuarios[Usuarios]
    router --> proyectos[Proyectos]
    router --> eventos[Eventos]

    login --> auth[AuthProvider<br/>contexto de sesión]
    dashboard --> auth
    usuarios --> auth
    proyectos --> auth
    eventos --> auth

    auth --> apiClient[api.ts<br/>fetch + Bearer]
    login --> apiClient
    dashboard --> apiClient
    usuarios --> apiClient
    proyectos --> apiClient
    eventos --> apiClient

    apiClient -->|HTTPS /api| backend[API Spring Boot]
```

| Capa | Archivos | Qué hace |
| --- | --- | --- |
| Rutas | `src/App.tsx` | Decide qué página se ve y aplica el guard por rol. |
| Páginas | `src/pages/*.tsx` | Formularios y tablas; no conocen la URL de la API. |
| Componentes | `src/components/Nav.tsx` | Navegación reutilizable. |
| Sesión | `src/auth.tsx` | Guarda el token y decodifica el rol. |
| Cliente HTTP | `src/api.ts` | Único lugar que conoce `VITE_API_URL` y el formato de las respuestas. |
| Estilos | `src/index.css` | Sistema visual propio, sin CDN. |

**Recorrido de un botón:** el formulario llama a una función de `api.ts`; `api.ts` agrega el token y hace `fetch`; la API responde; la página actualiza el estado. Si cambia la URL de la API, solo se toca `api.ts` o la variable de entorno.

## C3 — Componentes de la app Android

```mermaid
flowchart TB
    screens[Pantallas Compose<br/>Login, Home, Evento, Encuestas, Ajustes]
    screens --> viewmodels[ViewModels<br/>estado y eventos de UI]
    viewmodels --> repos[Repositorios<br/>Auth, Catálogo, Evento, Sync, Encuesta]
    repos --> local[Room<br/>DAO + entidades]
    repos --> remote[Retrofit<br/>SyncPassApi + DTO]
    remote -->|HTTPS /api| backend[API Spring Boot]
    local --> room[(SQLite del teléfono)]
    worker[SyncWorker<br/>WorkManager] --> repos
    scheduler[SyncScheduler] --> worker
```

| Capa | Archivos | Qué hace |
| --- | --- | --- |
| UI | `ui/screens/*.kt`, `ui/components/*.kt` | Muestra estado y dispara acciones; no conoce HTTP ni Room. Incluye Login, Register, ParticipantHome y Scanner. |
| Identidad | `domain/QrCodec.kt`, `RegisterScreen.kt`, `ParticipantHomeScreen.kt` | Autorregistro de Asistente, QR de identidad `SYNCPASS:ID:<uuid>` y QR de evento. |
| Cupo | `ui/viewmodel/ScannerViewModel.kt`, `data/repository/AccreditationRepository.kt` | Avisa antes de escanear si el evento está lleno y bloquea la acreditación local. |
| ViewModel | `ui/viewmodel/*.kt` | Expone estado inmutable y orquesta casos de uso. |
| Repositorios | `data/repository/*.kt` | Deciden si leen de Room o de la API y mapean DTO/entidad. |
| Remoto | `data/remote/SyncPassApi.kt`, `NetworkModule.kt` | Única capa que conoce Retrofit y la URL base. |
| Local | `data/local/*.kt` | Única capa que conoce Room y SQLite. |
| Trabajo en segundo plano | `sync/SyncWorker.kt`, `sync/SyncScheduler.kt` | Reintenta la cola pendiente cuando hay red. |

**Recorrido de un botón:** la pantalla llama al ViewModel; el ViewModel llama al repositorio; el repositorio escribe en Room con `sincronizado=0` y encola el trabajo; el worker toma la cola y la envía por Retrofit; la API responde y el repositorio marca `sincronizado=1`. Si no hay red, el dato queda en Room y se reintenta.

**Frontera de HTTP:** la única capa que construye requests, conoce la URL y define los DTO es `data/remote`. Los repositorios capturan `HttpException` o `IOException` solo para traducir un fallo de transporte a un mensaje de dominio; no abren conexiones ni conocen endpoints. Si se exigiera pureza total, ese `try/catch` se movería a un wrapper en `data/remote`; la separación de responsabilidades se mantiene.

## Conexión completa

```mermaid
sequenceDiagram
    participant U as Usuario
    participant W as Panel web
    participant A as App Android
    participant API as API Spring Boot
    participant DB as PostgreSQL

    U->>W: crea un proyecto
    W->>API: POST /api/proyectos (JWT)
    API->>DB: INSERT proyecto
    DB-->>API: fila
    API-->>W: proyecto creado

    U->>A: acredita a un participante
    A->>A: Room (sincronizado = 0)
    A->>API: POST /api/sync/lote (JWT)
    API->>DB: INSERT asistencia + encuesta
    DB-->>API: filas
    API-->>A: aceptados
    A->>A: Room (sincronizado = 1)

    U->>W: abre el dashboard
    W->>API: GET /api/dashboard/resumen (JWT)
    API->>DB: COUNT asistencias / encuestas
    DB-->>API: totales
    API-->>W: totales actualizados
```

## Autorregistro y QR de identidad

```mermaid
sequenceDiagram
    participant V as Vecino
    participant C as App o portal
    participant M as App del monitor
    participant API as API Spring Boot
    participant DB as PostgreSQL
    participant P as Panel

    V->>C: nombre, correo y clave
    C->>API: POST /api/auth/registro-publico
    API->>DB: INSERT usuario rol Asistente
    API-->>C: tokens (sesión iniciada)
    C-->>V: home con QR SYNCPASS:ID:<uuid>

    V->>M: muestra su QR
    M->>M: crea participante local (usuarioUuid)
    M->>M: verifica cupo antes de acreditar
    M->>API: POST /api/sync/lote (usuarioUuid)
    API->>DB: INSERT asistencia si hay cupo
    DB-->>API: fila
    API-->>M: aceptados
    API-->>P: dashboard actualizado
```

El QR de identidad es independiente del evento: el monitor lo escanea en cualquier taller y el backend atribuye la asistencia al `usuarioUuid`. Si el evento está lleno, la app bloquea el escaneo antes de crear la asistencia y la API vuelve a rechazarla al sincronizar; así no se promete una silla que no existe. El QR viejo por evento (`SYNCPASS:V1:<eventId>:<code>`) sigue funcionando para los participantes creados en el momento.

## Límites declarados

- El panel se sirve desde el mismo Spring Boot para simplificar el despliegue; sigue siendo un front React separado en código y en repositorio.
- Cognito está implementado como perfil alternativo, pero la entrega usa login local con usuarios sembrados.
- El autorregistro público está abierto: cualquiera con un correo válido puede crear una cuenta Asistente; para producción se agregaría verificación de correo y límite de intentos.
- La lectura de QR con cámara física no se volvió a probar en la última publicación; el ingreso manual del QR de identidad sí está cubierto.
- El aviso de cupo usa la ocupación local y, si hay red, `GET /api/eventos/{id}/ocupacion`; si el monitor está offline, la API sigue siendo la última barrera al sincronizar.
- La cobertura móvil es 96,08% de líneas (51,83% si se incluye la UI) con 160 pruebas; el reporte JaCoCo se genera con `./gradlew testDebugUnitTest jacocoTestReport`.
- El servicio de Railway puede reiniciarse sin perder datos; la base Supabase es un servicio aparte y sobrevive al contenedor.
