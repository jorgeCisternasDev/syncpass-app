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
        web[Panel web<br/>React 19 + TypeScript + Vite<br/>Mantine 9 + Atomic Design]
        app[App Android<br/>Kotlin + Compose + MVVM<br/>Room + WorkManager]
        gateway[API Gateway<br/>Spring Boot WebFlux<br/>CORS · rate limit · request-id]
        api[API REST<br/>Spring Boot 4 / Java 21]
        db[(PostgreSQL<br/>Supabase)]
    end

    cognito[Amazon Cognito<br/>opcional]

    usuario -->|HTTPS| web
    usuario -->|HTTPS| app
    web -->|HTTPS / y /api| gateway
    app -->|HTTPS /api| gateway
    gateway -->|proxy /**| api
    api -->|JPA / JDBC| db
    api -.->|solo perfil cognito| cognito
```

| Contenedor | Responsabilidad | Dónde vive |
| --- | --- | --- |
| Gateway | Enrutamiento, CORS, rate limit (600/min por IP) y request-id. Es la puerta del panel; la app también puede usarlo. | Railway; servicio `gateway`; fuente en `syncpass-gateway`. |
| Panel web | Login, dashboard, usuarios, proyectos y eventos. No habla con la base: solo con la API a través del gateway. | Servido por el mismo Spring Boot en `/`, detrás del gateway; fuente en `syncpass-web`. |
| App Android | Login, catálogo offline, acreditación por QR o código, encuestas y sincronización. Room es la fuente local; Retrofit es la única capa que conoce HTTP. | APK firmado; fuente en `syncpass-app`. |
| API | Autenticación, roles, reglas de negocio, idempotencia y persistencia. Es el único que toca PostgreSQL. | Railway; fuente en `syncpass-api`. |
| Base de datos | Proyectos, eventos, usuarios, asistencias y encuestas. | PostgreSQL administrado por **Supabase** (proyecto `syncpass`, región `us-west-2`). |

### Decisión de infraestructura (2026-11-29)

| Pieza | Elección | Motivo |
| --- | --- | --- |
| Gateway + API + panel | **Railway**, contenedores Docker con usuario no root | El gateway enruta; la API compila y clona/compila el panel; Railway solo ejecuta las imágenes. |
| Base de datos | **Supabase PostgreSQL** | Plan gratuito sin tarjeta; respaldo administrado, SSL y pooler IPv4. |
| EC2 | **No se usó** | El laboratorio AWS Academy está cerrado; AWS directo exige tarjeta; la suscripción Azure del Duoc es de solo lectura. |
| Alternativa | Cualquier VM con Docker (EC2, Azure, DigitalOcean) | Cambiando `UPSTREAM_URL`, `DATABASE_URL`, `DATABASE_USER` y `DATABASE_PASSWORD` los artefactos corren en otra parte; no hay código atado a Railway. |

La demo usa **gateway → API → PostgreSQL** para el panel; la app puede apuntar al gateway o a la API. El gateway está desplegado en Railway; Cognito sigue siendo opcional.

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

## C3 — Componentes del API Gateway

```mermaid
flowchart LR
    cliente[Panel o app] --> rate[RateLimitFilter<br/>600 req/min por IP]
    rate --> requestId[RequestIdFilter<br/>X-Request-Id]
    requestId --> routes[GatewayRoutes<br/>/gw/health + /**]
    routes --> proxy[ProxyHandler<br/>WebClient]
    proxy -->|proxy /**| api[API Spring Boot]
    config[GatewayConfig<br/>CORS] --> routes
```

| Capa | Archivos | Qué hace |
| --- | --- | --- |
| Entrada | `RateLimitFilter`, `RequestIdFilter` | Limita por IP y agrega trazabilidad a cada request. |
| Rutas | `GatewayRoutes` | Expone `/gw/health` y deriva el resto a la API. |
| Proxy | `ProxyHandler` | Copia método, headers y body con `WebClient`; quita CORS del upstream para manejarlo en el borde. |
| CORS | `GatewayConfig` | Configura `CorsWebFilter` y expone `X-Request-Id`. |
| Configuración | `application.yml` | `UPSTREAM_URL`, límite por minuto y orígenes permitidos. |
## C3 — Componentes del panel web

```mermaid
flowchart LR
    router[app/App.tsx<br/>wouter + Guard] --> pages[pages]
    pages --> ui[ui/atoms · molecules · organisms · templates<br/>Mantine 9]
    pages --> domain[domain/auth · catalogo]
    domain --> data[data/api.ts<br/>request<T>]
    data -->|HTTPS /api| gateway[API Gateway]
    gateway --> backend[API Spring Boot]
```

| Capa | Archivos | Qué hace |
| --- | --- | --- |
| Rutas | `src/app/App.tsx` | `wouter` + `Guard`: decide la pantalla y redirige sin sesión o sin rol. |
| Pantallas | `src/pages/*.tsx` | Formularios y tablas; no conocen la URL de la API. |
| UI | `src/ui/atoms`, `molecules`, `organisms`, `templates` | Atomic Design sobre Mantine 9. |
| Dominio | `src/domain/auth.tsx`, `catalogo.ts` | Sesión, roles, validaciones y conversión de formularios. |
| Datos | `src/data/api.ts` | Único lugar que conoce `VITE_API_URL`, `request<T>` y el contrato. |
| UI lib | `@mantine/core` | Botones, inputs, tablas, tarjetas y tema oscuro. |
| Estilos | `src/index.css` | Layout propio sobre la UI lib. |

**Recorrido de un botón:** la página usa `api.ts`, que agrega el Bearer y hace `fetch` a la API; el gateway enruta; la API responde; el dominio actualiza el estado y la UI se repinta.

## C3 — Componentes de la app Android

```mermaid
flowchart TB
    screens[ui/screens<br/>Screen.kt] --> viewmodels[ui/screens<br/>ViewModel.kt]
    viewmodels --> repos[data/repository<br/>*Repository.kt]
    repos --> local[data/local<br/>Room + DAO]
    repos --> remote[data/remote<br/>Api.kt + Retrofit]
    remote -->|HTTPS /api| gateway[API Gateway]
    local --> room[(SQLite del teléfono)]
    worker[sync/SyncWorker<br/>WorkManager] --> repos
    di[di/AppModule<br/>Hilt] --> viewmodels
    di --> repos
```

| Capa | Archivos | Qué hace |
| --- | --- | --- |
| UI | `ui/screens/*Screen.kt` | Compose; muestra estado y dispara acciones; no conoce HTTP ni Room. |
| ViewModel | `ui/screens/*ViewModel.kt` | `StateFlow` y `uiState`; orquesta el repositorio. |
| Repositorios | `data/repository/*.kt` | Deciden Room o API y mapean entidades/DTO. |
| Local | `data/local/*.kt` | Room, DAO y entidades; la cola offline vive aquí. |
| Remoto | `data/remote/Api.kt` | Retrofit y DTO; única capa que conoce la URL base. |
| Sync | `sync/SyncWorker.kt` | WorkManager, `NetworkType.CONNECTED` y `Result.retry()`. |
| DI | `di/AppModule.kt` | Hilt; conecta ViewModels, repositorios y fuentes. |

**Recorrido de una acreditación:** la pantalla llama al ViewModel; el ViewModel al repositorio; el repositorio escribe en Room con `sincronizado=false` y encola el trabajo; el worker envía el lote por Retrofit; la API responde y el repositorio marca `sincronizado=true`. Sin red, el dato sigue en Room.

## Conexión completa

```mermaid
sequenceDiagram
    participant U as Usuario
    participant W as Panel web
    participant A as App Android
    participant G as API Gateway
    participant API as API Spring Boot
    participant DB as PostgreSQL

    U->>W: crea un proyecto
    W->>G: POST /api/proyectos (JWT)
    G->>API: proxy
    API->>DB: INSERT proyecto
    DB-->>API: fila
    API-->>G: proyecto creado
    G-->>W: proyecto creado

    U->>A: acredita a un participante
    A->>A: Room (sincronizado = 0)
    A->>G: POST /api/sync/lote (JWT)
    G->>API: proxy
    API->>DB: INSERT asistencia + encuesta
    DB-->>API: filas
    API-->>G: aceptados
    G-->>A: aceptados
    A->>A: Room (sincronizado = 1)

    U->>W: abre el dashboard
    W->>G: GET /api/dashboard/resumen (JWT)
    G->>API: proxy
    API->>DB: COUNT asistencias / encuestas
    DB-->>API: totales
    API-->>G: totales actualizados
    G-->>W: totales actualizados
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
- La cobertura móvil medida con Robolectric es 2,6% y no es representativa; se declara en vez de maquillarla.
- El servicio de Railway puede reiniciarse sin perder datos; la base Supabase es un servicio aparte y sobrevive al contenedor.
