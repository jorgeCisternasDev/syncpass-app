# Changelog

Todos los cambios relevantes de este proyecto se documentan en este archivo.
Formato y reglas: plan escrito **antes** de implementar, un item = un cambio pequeno y verificable,
`[x]` solo cuando compila y se verifico, `[!]` cuando queda bloqueado.

## [No lanzado] — 2026-11-07 — Flujos de negocio (nota 3)

### Contexto

La clase del 06-11-2026 cerro la nota 2 y definio la nota 3: **flujos de negocio**, no CRUD aislado.
El ejemplo textual de la profesora: crear un evento, que otra persona se registre, que llene la
encuesta y poder mirar cuanta gente la completo. Tambien quedaron pendientes el grupo completo de
Retrofit y los tests de Android.

### Plan

#### Hito 9 — Mantenedores

- [x] Formulario de proyecto (crear, editar, eliminar) con validacion y confirmacion de borrado.
- [x] Formulario de taller (crear, editar, eliminar) con fecha/hora, cupos, recinto y ubicacion.
- [x] Rutas tipadas `ProyectoForm` y `EventoForm` en `Destino` + `NavHost`.
- [x] Acciones visibles solo para Coordinador; Monitor y Asistente quedan en lectura.

#### Hito 10 — Inscripcion y flujo completo

- [x] `AsistenciaEntity.estado` (`INSCRITO` / `PRESENTE`) con migracion Room 1 → 2.
- [x] `EventoRepository.inscribirse()` con validacion de rol, duplicado y cupo.
- [x] La acreditacion reutiliza la fila inscrita y la pasa a `PRESENTE`.
- [x] Encuesta habilitada solo con estado `PRESENTE`.
- [x] Indicadores: inscritos, presentes, encuestas y porcentaje de participacion.

#### Hito 11 — Red y pruebas

- [x] `CatalogoApi`: GET/POST/PUT/DELETE de proyectos y talleres.
- [x] Replicacion *best effort* del catalogo cuando `MODO_DEMO = false`.
- [x] `FormulariosTest`: 12 pruebas de validacion y del calculo de participacion.
- [x] `gradle.properties` con `-Dfile.encoding=Cp1252` para que los tests carguen con rutas con tilde.

#### Hito 12 — Documentacion

- [x] `docs/DIAGRAMAS.md` con Mermaid: capas, ER, secuencia del flujo y estados.
- [x] `REQUERIMIENTOS.md` y `ARQUITECTURA.md` actualizados (RF-13 a RF-16, RN-16 a RN-19, CA-14 a CA-18).
- [x] `README.md` con el guion de demo de la nota 3 y el requisito de JDK 21.

### Agregado

- Dos mantenedores completos con validacion en vivo y errores agrupados.
- Inscripcion previa con estado intermedio visible (`INSCRITO`) y cupo compartido con la acreditacion.
- Panel de participacion: `respuestas / acreditados` en porcentaje.
- CRUD del catalogo en Retrofit y diagramas de arquitectura en Mermaid.

### Cambiado

- Room pasa a version 2 con `MIGRACION_1_2`; las filas existentes se interpretan como `PRESENTE`.
- `MODO_DEMO = true` queda como valor por defecto para poder demostrar sin backend.
- Las tarjetas de taller muestran inscritos y presentes por separado.

### Verificacion

- `./gradlew :app:assembleDebug` — OK
- `./gradlew :app:testDebugUnitTest` — OK (20 pruebas, 0 fallos)

### Pendiente

- Backend Spring Boot real: el repositorio trae los contratos, no la implementacion.
- Reintento automatico de cambios de catalogo cuando el backend no responde (hoy queda local).
- Validar la migracion 1 → 2 en un dispositivo con datos reales de la version anterior.

## [No lanzado] — 2026-10-30

### Contexto

Reconstruccion del encargo de DSY1105 a partir de tres fuentes: el caso oficial CITT (`caso.pdf`,
producto **SyncPass**), la guia de referencia del docente (`docentedev/fs2-mobile`, caso "Disco") y
la transcripcion de la clase del 22-10-2026. El docente no entrego rubrica formal; el entregable se
alinea con el caso y con el stack declarado como obligatorio (Kotlin, Compose, Material 3, MVVM,
Room, Retrofit, API REST Spring Boot).

### Plan

#### Hito 0 — Esqueleto compilable (puerta obligatoria)

- [x] Crear `CHANGELOG.md` con el plan completo.
- [x] Crear el proyecto Android base (`cl.duoc.syncpass`, `minSdk 26`, `targetSdk 35`).
- [x] Agregar solo las librerias iniciales (Compose, Material 3, Navigation, Room/KSP, Hilt, Retrofit).
- [x] Agregar camara y QR (CameraX, ML Kit Barcode, ZXing).
- [x] Compilar el esqueleto antes de implementar funcionalidades (`:app:assembleDebug`).

#### Hito 1 — Capa de datos

- [x] `RolEntity`, `UsuarioEntity`, `UsuarioRolCrossRef`.
- [x] `ProyectoEntity`, `EventoEntity`, `AsistenciaEntity`, `EncuestaEntity`.
- [x] Proyecciones de lectura (`ProyectoResumen`, `EventoResumen`, `EventoParaAsistente`,
      `AsistenciaConNombre`, `EncuestaConNombre`, `MetricasEvento`, `EstadoCola`).
- [x] DAOs separados por responsabilidad (`UsuarioDao`, `CatalogoDao`, `RegistroDao`).
- [x] `SyncPassDatabase` con las 7 entidades y esquema exportado.
- [x] `SembradorDemo` con datos ficticios y IDs estables.

#### Hito 2 — Navegacion base

- [x] `Destino` como `sealed class` con patrones y `ruta()`.
- [x] `SyncPassNavHost` con grafo raiz por estado de sesion.
- [x] Barra inferior (Inicio / Perfil) y boton volver en pantallas secundarias.

#### Hito 3 — Sesion

- [x] `LoginScreen` + `LoginViewModel` con validaciones y estados de carga/error.
- [x] `AuthRepository` con dos caminos: local (demo) y remoto (JWT).
- [x] `SesionStore` con DataStore + auto-login.
- [x] `TokenInterceptor` y `LectorJwt` (grupos `cognito:groups`).
- [x] Logout que limpia sesion y back stack.

#### Hito 4 — Flujo del coordinador y del monitor

- [x] `HomeScreen` con lista de proyectos segun rol.
- [x] `ProyectoDetalleScreen` con talleres y cupos.
- [x] `EventoDetalleScreen` con QR, acreditacion, indicadores, acreditados y encuestas.
- [x] Acreditacion con validacion de cupo, duplicados y ubicacion (Haversine).

#### Hito 5 — Flujo del asistente

- [x] Home con talleres, estado de acreditacion y acceso a encuesta.
- [x] Acreditacion leyendo el QR del taller.
- [x] `EncuestaScreen` con escalas 1–5 y comentario.

#### Hito 6 — QR

- [x] `CodigoQr` con formatos `SYNCPASS:EVENTO:` y `SYNCPASS:ASISTENTE:`.
- [x] Generacion de imagen con ZXing + dialogo de visualizacion.
- [x] Escaneo con CameraX + ML Kit, con permiso en caliente.
- [x] Entrada manual como respaldo.

#### Hito 7 — Offline y sincronizacion

- [x] Banderas `sincronizado` / `sincronizada` en la cola.
- [x] `SincronizacionRepository` con envio por lotes y modo simulado declarado.
- [x] `SyncWorker` con Hilt y restriccion de red.
- [x] Indicador de cola y "Sincronizar ahora" en Home y Perfil.

#### Hito 8 — Calidad y cierre

- [x] Identidad visual propia (verde petroleo + ambar, tema claro/oscuro).
- [x] Componentes reutilizables (barra, tarjetas, etiquetas, estados vacios, campos).
- [x] Pruebas unitarias de QR y geolocalizacion.
- [x] Documentacion: `README.md`, `docs/REQUERIMIENTOS.md`, `docs/ARQUITECTURA.md`.
- [x] Verificacion de compilacion y pruebas.

### Agregado

- Aplicacion completa con 6 pantallas, 7 ViewModels y 3 repositorios.
- Modelo de datos con tres roles funcionales (Coordinador, Monitor, Asistente) en relacion N:M.
- Cola offline con reintento en segundo plano y sincronizacion manual.
- Validacion referencial de ubicacion por radio del recinto.

### Verificacion

- `./gradlew :app:assembleDebug` — OK
- `./gradlew :app:testDebugUnitTest` — OK

### Notas

- `MODO_DEMO = true` por defecto: la app es demostrable sin backend. Con
  `MODO_DEMO = false` y `API_BASE_URL` apuntando al backend Spring Boot, el login y la subida por
  lotes van contra la API real.
- Sin migraciones de Room (version 1, `fallbackToDestructiveMigration`): decision de MVP.
