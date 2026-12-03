# Diagramas — SyncPass

Diagramas en Mermaid. Se ven en GitHub, en el preview Markdown de Android Studio y en VS Code con
la extensión de Mermaid. Cada diagrama apunta a lo que se corrige en la nota 3: los **flujos de
negocio**, no solo los mantenedores.

---

## 1. Arquitectura por capas

```mermaid
flowchart TD
    UI["UI · Compose + Material 3<br/>login · home · proyecto · evento · encuesta · perfil<br/>proyecto-form · evento-form"]
    VM["ViewModels (Hilt)<br/>Sesion · Login · Home · Proyecto · Evento<br/>Encuesta · Perfil · ProyectoForm · EventoForm"]
    REPO["Repositories<br/>Auth · Evento · Sincronizacion · Ubicacion"]

    ROOM[("Room / SQLite<br/>entidades + DAOs + proyecciones")]
    RETRO["Retrofit + OkHttp<br/>AuthApi · SyncApi · CatalogoApi"]
    API["API REST Spring Boot<br/>auth · sync · proyectos · eventos"]

    UI -->|"eventos y UiState (StateFlow)"| VM
    VM -->|"suspend + Flow"| REPO
    REPO --> ROOM
    REPO --> RETRO
    RETRO --> API
    API -.->|"JWT / lote"| RETRO
```

La UI no toca Room ni Retrofit. Los formularios validan en el ViewModel, pero la regla de negocio
vive en `EventoRepository`: si mañana otra pantalla crea talleres, hereda la misma validación.

---

## 2. Modelo de datos

```mermaid
erDiagram
    ROLES ||--o{ USUARIO_ROL : asigna
    USUARIOS ||--o{ USUARIO_ROL : tiene
    PROYECTOS ||--o{ EVENTOS : contiene
    USUARIOS ||--o{ ASISTENCIAS : registra
    EVENTOS ||--o{ ASISTENCIAS : recibe
    USUARIOS ||--o{ ENCUESTAS : responde
    EVENTOS ||--o{ ENCUESTAS : evalua

    ROLES {
        long rolId PK
        string nombreRol
    }
    USUARIOS {
        long usuarioId PK
        string nombre
        string email
        string identificadorSintetico
    }
    PROYECTOS {
        long proyectoId PK
        string titulo
        string areaTematica
        string unidadVecinal
        long fechaInicio
        long fechaTermino
        string estado
    }
    EVENTOS {
        long eventoId PK
        long proyectoId FK
        string nombre
        long fechaHora
        int cuposMax
        string recinto
        double latitud
        double longitud
        int radioMetros
    }
    ASISTENCIAS {
        long eventoId PK
        long usuarioId PK
        long timestamp
        boolean validado
        boolean sincronizado
        string estado "INSCRITO | PRESENTE"
    }
    ENCUESTAS {
        long encuestaId PK
        long eventoId FK
        long usuarioId FK
        int satisfaccion
        int utilidad
        string comentario
        long fecha
        boolean sincronizada
    }
```

`asistencias` usa PK compuesta (`eventoId`, `usuarioId`): una persona no puede tener dos filas en el
mismo taller. La inscripción y la acreditación son **estados de la misma fila**, no tablas separadas.

---

## 3. Flujo de negocio completo (nota 3)

```mermaid
sequenceDiagram
    autonumber
    actor C as Coordinador
    actor A as Asistente
    participant UI as App SyncPass
    participant Repo as EventoRepository
    participant Room as Room (SQLite)
    participant API as Backend Spring Boot

    C->>UI: Crear proyecto y taller (formulario validado)
    UI->>Repo: guardarProyecto / guardarEvento
    Repo->>Room: INSERT proyecto / evento
    Repo-->>API: POST api/proyectos · api/eventos (si MODO_DEMO=false)
    Note over Room: El taller aparece al instante en el Home del asistente (Flow)

    A->>UI: Abrir taller e "Inscribirme"
    UI->>Repo: inscribirse(eventoId, usuarioId)
    Repo->>Room: INSERT asistencia estado=INSCRITO
    Note over Room: Valida cupo, duplicados y rol

    A->>UI: El día del taller escanea el QR del evento
    UI->>Repo: acreditarseConQrDeEvento
    Repo->>Room: UPDATE asistencia estado=PRESENTE + timestamp + GPS
    Note over Repo: Valida radio (Haversine) y cupo

    A->>UI: Responde la encuesta inmediata
    UI->>Repo: guardarEncuesta
    Repo->>Room: INSERT encuesta (solo si estado=PRESENTE)

    C->>UI: Abre el taller y mira los indicadores
    UI->>Room: SELECT métricas del evento
    Room-->>UI: inscritos · presentes · encuestas · % participación · satisfacción
```

---

## 4. Estados de una asistencia

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE
    PENDIENTE --> INSCRITO: inscribirse()
    PENDIENTE --> PRESENTE: acreditar() en puerta
    INSCRITO --> PRESENTE: acreditar() en puerta
    PRESENTE --> [*]

    note right of INSCRITO
        Ocupa cupo.
        Todavía no puede responder la encuesta.
    end note

    note right of PRESENTE
        Ya está dentro del recinto.
        Puede responder la encuesta una vez.
    end note
```

Reglas asociadas:

| Regla | Comportamiento |
| --- | --- |
| Cupo | Se cuenta sobre inscritos + presentes (`contarRegistrados`). |
| Duplicado | La PK compuesta impide dos filas; el repositorio responde "ya inscrito" o "ya presente". |
| Encuesta | Solo con estado `PRESENTE`; se actualiza si ya existía. |
| Coordinador | No se inscribe como asistente (RN-02). |

---

## 5. Sincronización

```mermaid
flowchart LR
    ACC["Inscripción / acreditación / encuesta"] --> ROOM[("Room<br/>sincronizado = false")]
    ROOM --> UI["UI reactiva (Flow)"]
    ROOM --> WM["WorkManager<br/>restricción: red disponible"]
    WM --> LOTE["POST api/sync/lote"]
    LOTE -->|"200"| OK["marcar sincronizado = true"]
    LOTE -->|"error"| RETRY["Result.retry()<br/>datos intactos"]

    CAT["Mantenedor de proyecto/taller"] --> ROOM2[("Room")]
    ROOM2 -.->|"MODO_DEMO = false"| API["POST / PUT / DELETE<br/>api/proyectos · api/eventos"]
```

La app es **local-first**: el mantenedor guarda primero en Room y la UI se actualiza al instante.
Fuera del modo demo, el cambio se replica al backend como *best effort*; si no hay red, queda
guardado en el dispositivo y la UI no pierde el dato.
