# Requerimientos — SyncPass

Especificacion funcional y tecnica del MVP construido para el caso CITT de **DSY1105 Desarrollo de
Aplicaciones Moviles**. Este documento describe **que problema se resuelve** y **que comportamientos
se esperan**; el detalle de implementacion esta en `ARQUITECTURA.md`.

> **Alcance:** MVP academico, datos 100 % ficticios, sin datos personales reales, sin credenciales
> productivas y sin uso de sistemas internos del socio formador.

---

## 1. Objetivo del producto

SyncPass digitaliza la operacion en terreno de proyectos de vinculacion comunitaria:

1. el equipo coordinador publica proyectos y talleres;
2. los participantes se acreditan en la entrada leyendo un QR (menos de 5 segundos por persona);
3. la asistencia queda registrada con marca temporal y coordenada referencial **sin necesidad de
   senal**;
4. la encuesta de valoracion se responde en el mismo momento y lugar;
5. al recuperar red, todo se sube al backend por lotes.

### Problema que resuelve

| Situacion actual | Con SyncPass |
| --- | --- |
| Planillas impresas que se pierden o se mojan | Registro digital en el dispositivo |
| Filas de 15–20 minutos en el acceso | Acreditacion por QR en menos de 5 segundos |
| Encuestas por correo dias despues (< 15 % de respuesta) | Encuesta inmediata al terminar el taller |
| Unidades vecinales sin cobertura | Operacion 100 % offline con cola de sincronizacion |
| Digitacion manual de cientos de horas-hombre | Exportacion directa desde la base local/backend |

---

## 2. Alcance

### 2.1 Incluido en el MVP

- Autenticacion por correo y contrasena contra API REST (o base local en modo demo).
- Auto-login con la sesion persistida.
- Tres roles funcionales: Coordinador, Monitor, Asistente.
- Home diferenciado por rol.
- Listado de proyectos comunitarios y de sus talleres.
- **Mantenedor de proyectos**: crear, editar y eliminar con formulario validado.
- **Mantenedor de talleres**: crear, editar y eliminar con formulario validado (fecha/hora, cupos, recinto y ubicacion referencial).
- **Inscripcion previa del asistente** al taller, con validacion de cupo.
- QR de taller y QR personal de asistente (generacion y lectura).
- Acreditacion de asistentes con validacion de cupo y de ubicacion referencial.
- Encuesta de valoracion (satisfaccion y utilidad de 1 a 5, comentario libre).
- Metricas del taller: inscritos, acreditados, encuestas, **porcentaje de participacion**, promedio de
  satisfaccion y pendientes de subida.
- Cola offline con sincronizacion manual y en segundo plano (WorkManager).
- Perfil con credencial QR y cierre de sesion.
- Datos demo sembrados la primera vez.

### 2.2 Fuera de alcance

- Backend propio entregado en este repositorio (se consume, no se implementa).
- Recuperacion de contrasena, biometria, notificaciones push.
- Multi-tenant, panel web, reportes PDF/Excel.
- Carga masiva de asistentes o importacion de planillas.
- Firma digital y geolocalizacion continua.

---

## 3. Actores y roles

| Actor | Permisos |
| --- | --- |
| **Coordinador/a de proyecto** | Administrar proyectos y talleres (crear, editar, eliminar); ver todos los proyectos y talleres; mostrar el QR del taller; acreditar asistentes; ver asistencias, encuestas y metricas. |
| **Monitor/a voluntario** | Ver proyectos y talleres; acreditar asistentes en puerta; ver asistencias y metricas. |
| **Asistente comunitario** | Ver talleres publicados; inscribirse en un taller; escanear el QR del taller para acreditarse; responder la encuesta; mostrar su QR personal. |
| **Sistema** | Valida reglas de negocio, persiste localmente, genera/lee QR y sincroniza. |

Un usuario puede tener varios roles (relacion N:M). Si los tiene, se aplica la prioridad declarada en
`RN-10`.

---

## 4. Requerimientos funcionales

Prioridad: **M** obligatorio, **S** deseable, **C** opcional.

### RF-01 — Inicio de sesion (M)

- Pantalla inicial con correo y contrasena, boton "Ingresar".
- `MODO_DEMO = false`: `POST api/auth/login`; se guardan `accessToken`, `refreshToken` e `idToken`.
- Los grupos del JWT (`cognito:groups`) determinan el rol y por tanto el home.
- Si no hay rol reconocible se muestra error y no se navega.
- Mientras autentica se muestra indicador de carga y el boton queda deshabilitado.
- La sesion se restaura al abrir la app (auto-login) sin volver a pedir credenciales.

### RF-02 — Datos demo (M)

- Se siembran roles, usuarios ficticios, dos proyectos, tres talleres y una acreditacion de ejemplo.
- Solo ocurre si la base esta vacia; nunca en cada login.

### RF-03 — Home por rol (M)

- **Coordinador/Monitor:** lista de proyectos con estado, area tematica, unidad vecinal y cantidad de
  talleres. Tocar un proyecto abre sus talleres. El coordinador ve el acceso "Nuevo proyecto".
- **Asistente:** lista de talleres con estado `PRESENTE`/`INSCRITO`/`PENDIENTE` y si la encuesta ya
  fue respondida; accesos a "Escanear QR", "Mi QR" e ingreso manual.
- Ambos muestran el aviso de cola offline cuando hay registros sin subir.

### RF-04 — Proyecto y talleres (M)

- Muestra datos del proyecto (estado, area, unidad vecinal, vigencia, descripcion).
- Lista los talleres con fecha, recinto y cupos ocupados.

### RF-05 — Detalle del taller (M)

- Muestra nombre, fecha/hora, recinto, cupos y radio de validacion.
- **Coordinador/Monitor:** "Mostrar QR del taller", "Acreditar escaneando QR" e ingreso manual.
- **Coordinador:** acceso a editar el taller desde la barra de titulo.
- **Asistente:** estado (`PRESENTE`, `INSCRITO` o `PENDIENTE`), boton "Inscribirme" mientras no este
  inscrito y acceso a la encuesta (habilitado solo si esta acreditado).
- Panel de indicadores: inscritos, acreditados, encuestas, porcentaje de participacion, promedio de
  satisfaccion y pendientes de subir.
- Lista de personas con su estado (inscrito o presente), identificador sintetico, tipo de
  participante, hora, validacion por ubicacion y estado de sincronizacion.
- Lista de encuestas con estrellas y comentario (solo operadores).

### RF-06 — Acreditacion por QR (M)

- El monitor/coordinador lee el QR personal del asistente (`SYNCPASS:ASISTENTE:{id}`).
- El asistente lee el QR del taller (`SYNCPASS:EVENTO:{id}`).
- Al acreditar se registra: evento, asistente, timestamp, coordenada, validado y sincronizado.
- Si la persona estaba **inscrita**, la misma fila pasa a `PRESENTE`; si llega sin inscripcion, se
  crea la fila como `PRESENTE` (walk-in).
- Una acreditacion repetida no duplica: informa "ya estaba acreditado".
- Un QR invalido o del tipo equivocado muestra error sin cerrar la app.
- Si se supera el cupo del taller, no se acredita.

### RF-07 — Validacion de ubicacion (S)

- Si hay coordenada conocida y el taller tiene referencia, se calcula la distancia (Haversine).
- Dentro del radio → `validado = true`. Fuera o sin ubicacion → `validado = false` (queda "a revisar").
- Nunca se bloquea la acreditacion por falta de ubicacion: primero se registra, luego se revisa.

### RF-08 — Encuesta de valoracion (M)

- Dos escalas de 1 a 5 (satisfaccion y utilidad) y comentario opcional.
- Solo se acepta si existe acreditacion previa (RN-05).
- Se guarda al instante en el dispositivo y entra a la cola de sincronizacion.

### RF-09 — Sincronizacion (M)

- Todo registro nace como no sincronizado.
- "Sincronizar ahora" sube la cola (`POST api/sync/lote`) y marca lo confirmado.
- WorkManager reintenta en segundo plano al recuperar red, sin perder registros.
- En modo demo la confirmacion es simulada y la UI lo declara explicitamente.

### RF-10 — Perfil (M)

- Nombre, correo, rol, identificador sintetico, tipo de participante y roles asignados.
- QR personal, estado de la cola offline y cierre de sesion.
- El logout limpia la sesion y devuelve al login sin dejar rastro en el back stack.

### RF-11 — Navegacion (M)

- Barra inferior con Inicio y Perfil; barra de titulo con boton volver en pantallas secundarias.
- El boton atras del sistema funciona en todo el flujo.

### RF-12 — Escaneo con respaldo manual (S)

- Permiso de camara solicitado en caliente.
- Vista previa con deteccion del primer QR valido.
- Siempre existe la alternativa de transcribir el codigo a mano.

### RF-13 — Mantenedor de proyectos (M)

- Solo el rol Coordinador ve el acceso "Nuevo proyecto" y las acciones de editar/eliminar.
- Campos: titulo, descripcion, area tematica, unidad vecinal, fecha de inicio, fecha de termino y
  estado (`Planificado`, `En ejecucion`, `Cerrado`).
- Validacion en tiempo real y resumen de errores: titulo 5–80 caracteres, descripcion 10–300,
  area y unidad obligatorias, termino posterior al inicio, estado valido.
- Al guardar, el proyecto aparece de inmediato en el Home por `Flow`.
- Eliminar un proyecto elimina en cascada sus talleres, asistencias y encuestas (con confirmacion).

### RF-14 — Mantenedor de talleres (M)

- Se abre desde el detalle del proyecto ("Nuevo taller") o desde el detalle del taller (editar).
- Campos: nombre, fecha, hora, cupos maximos, recinto, latitud, longitud y radio de validacion.
- Validacion: nombre 5–80 caracteres, fecha/hora futura, cupos 1–500, recinto obligatorio, radio
  50–1000 m, latitud y longitud juntas o ambas vacias, coordenadas dentro de rango.
- Al guardar, el taller aparece de inmediato en la lista del proyecto y en el Home del asistente.
- Eliminar un taller elimina en cascada sus asistencias y encuestas (con confirmacion).

### RF-15 — Inscripcion previa del asistente (M)

- El asistente abre un taller y presiona "Inscribirme en el taller".
- Se valida que no sea coordinador, que no tenga ya una fila y que quede cupo.
- La inscripcion se guarda con estado `INSCRITO`, `sincronizado = false` y sin ubicacion.
- La UI muestra `INSCRITO` y deshabilita el boton; el dia del evento la acreditacion la pasa a
  `PRESENTE` sin duplicar la fila.
- Si el taller ya esta lleno, se informa y no se registra.

### RF-16 — Participacion en la encuesta (M)

- El panel de indicadores muestra el porcentaje de personas presentes que respondieron la encuesta
  (`respuestas / acreditados`).
- Sin presentes, el porcentaje es 0% y la UI lo declara.
- El calculo se hace en la proyeccion `MetricasEvento` y tiene prueba unitaria.

---

## 5. Reglas de negocio

| ID | Regla |
| --- | --- |
| RN-01 | Un usuario puede tener varios roles y un rol varios usuarios (N:M). |
| RN-02 | Un coordinador no puede inscribirse ni acreditarse como asistente de su propio taller. |
| RN-03 | Existe una sola fila por evento y usuario (PK compuesta); la inscripcion y la acreditacion son estados de esa fila. |
| RN-04 | Toda inscripcion o acreditacion nace con `sincronizado = false`. |
| RN-05 | Solo se acepta encuesta de un usuario con estado `PRESENTE` en ese taller. |
| RN-06 | Una encuesta por evento y usuario; se actualiza si ya existia. |
| RN-07 | El rol Monitor y el rol Coordinador pueden acreditar; el Asistente no. |
| RN-08 | El Asistente solo puede acreditarse a si mismo leyendo el QR del taller. |
| RN-09 | No se inscribe ni se acredita si el taller alcanzo `cuposMax`, contando inscritos y presentes. |
| RN-10 | Con varios roles se prioriza Coordinador > Monitor > Asistente. |
| RN-11 | `SYNCPASS:EVENTO:{id}` identifica un taller; `SYNCPASS:ASISTENTE:{id}` identifica a una persona. |
| RN-12 | Un QR con prefijo, tipo o identificador invalido se rechaza sin excepcion. |
| RN-13 | Un usuario sin rol reconocible no puede ingresar. |
| RN-14 | Borrar un proyecto elimina en cascada sus talleres, acreditaciones y encuestas. |
| RN-15 | Ninguna marcacion se pierde por falta de red: se conserva localmente hasta confirmarse. |
| RN-16 | La inscripcion previa ocupa cupo igual que una acreditacion. |
| RN-17 | Un asistente sin inscripcion puede acreditarse en puerta si queda cupo (walk-in). |
| RN-18 | Solo el Coordinador administra proyectos y talleres; Monitor y Asistente tienen acceso de lectura. |
| RN-19 | Un proyecto o taller con datos asociados no se borra sin confirmacion explicita. |

---

## 6. Modelo de datos

```text
roles 1 ─── N usuario_rol N ─── 1 usuarios
usuarios 1 ─── N proyectos            (via eventos)
proyectos 1 ─── N eventos
usuarios N ─── N eventos               (asistencias, PK compuesta)
usuarios 1 ─── N encuestas             (unica por evento)
```

### Tablas

| Tabla | Campos principales |
| --- | --- |
| `roles` | `rolId` (PK), `nombreRol` (unico) |
| `usuarios` | `usuarioId` (PK), `nombre`, `email` (unico), `claveDemo`, `tipoParticipante`, `identificadorSintetico`, `activo` |
| `usuario_rol` | `usuarioId` + `rolId` (PK compuesta, FKs CASCADE) |
| `proyectos` | `proyectoId` (PK), `titulo`, `descripcion`, `areaTematica`, `unidadVecinal`, `fechaInicio`, `fechaTermino`, `estado` |
| `eventos` | `eventoId` (PK), `proyectoId` (FK CASCADE), `nombre`, `fechaHora`, `cuposMax`, `recinto`, `latitud`, `longitud`, `radioMetros` |
| `asistencias` | `eventoId` + `usuarioId` (PK compuesta), `timestamp`, `validado`, `sincronizado`, `latitud`, `longitud`, `estado` (`INSCRITO` / `PRESENTE`) |
| `encuestas` | `encuestaId` (PK), `eventoId`, `usuarioId`, `satisfaccion` (1–5), `utilidad` (1–5), `comentario`, `fecha`, `sincronizada` |

Proyecciones de lectura: `ProyectoResumen`, `EventoResumen`, `EventoParaAsistente`,
`AsistenciaConNombre`, `EncuestaConNombre`, `MetricasEvento`, `EstadoCola`.

---

## 7. Pantallas

| Pantalla | Rol | Contenido |
| --- | --- | --- |
| Login | Publico | Credenciales, accesos demo, errores |
| Home | Todos | Proyectos (operadores) o talleres (asistente), avisos de cola |
| Proyecto | Todos | Datos del proyecto y sus talleres |
| Detalle del taller | Todos | QR, acreditacion, inscripcion, indicadores, personas y encuestas |
| Encuesta | Asistente | Satisfaccion, utilidad, comentario |
| Perfil | Todos | Datos, credencial QR, cola, logout |
| Formulario de proyecto | Coordinador | Crear, editar y eliminar proyecto |
| Formulario de taller | Coordinador | Crear, editar y eliminar taller |

---

## 8. Criterios de aceptacion

```gherkin
CA-01 Login de coordinador
  Dado el usuario coordinador@syncpass.demo
  Cuando ingreso correo y clave y presiono "Ingresar"
  Entonces veo el home con los proyectos comunitarios
  Y puedo abrir un proyecto y sus talleres

CA-02 Login de asistente
  Dado el usuario vecino@syncpass.demo
  Cuando ingreso correo y clave
  Entonces veo mis talleres con su estado de acreditacion
  Y veo el boton para escanear el QR del taller

CA-03 Credenciales invalidas
  Cuando ingreso una clave incorrecta
  Entonces veo "Correo o contrasena incorrectos" y no navego

CA-04 Usuario sin rol
  Cuando un usuario autenticado no tiene rol reconocible
  Entonces veo un mensaje de error y no navego

CA-05 Mostrar QR del taller
  Dado que estoy en el detalle de un taller como coordinador
  Cuando presiono "Mostrar QR del taller"
  Entonces veo el QR con contenido SYNCPASS:EVENTO:{id}

CA-06 Acreditar escaneando
  Dado que estoy en el detalle de un taller como monitor
  Cuando escaneo el QR valido de un asistente
  Entonces queda registrado como PRESENTE con hora y validacion
  Y el contador de acreditados se actualiza

CA-07 Acreditacion duplicada
  Cuando escaneo dos veces al mismo asistente
  Entonces se informa "ya estaba acreditado" y no se duplica el registro

CA-08 QR invalido
  Cuando escaneo un codigo que no es de SyncPass
  Entonces veo un mensaje de error y la app sigue funcionando

CA-09 Cupo completo
  Dado un taller con el cupo lleno
  Cuando intento acreditar a otra persona
  Entonces no se registra y se informa el motivo

CA-10 Encuesta
  Dado que estoy acreditado en un taller
  Cuando respondo satisfaccion, utilidad y comentario y guardo
  Entonces la encuesta queda guardada localmente y aparece en la cola

CA-11 Encuesta sin acreditacion
  Dado que no estoy acreditado en el taller
  Cuando intento responder la encuesta
  Entonces el sistema no la guarda y explica que debo acreditarme primero

CA-12 Cola offline y sincronizacion
  Dado que existen registros sin subir
  Cuando presiono "Sincronizar ahora" con red disponible
  Entonces se envian y se marcan como sincronizados

CA-13 Persistencia
  Cuando cierro y vuelvo a abrir la app
  Entonces sigo con la sesion iniciada y los registros siguen ahi

CA-14 Crear proyecto
  Dado el usuario coordinador@syncpass.demo
  Cuando completo el formulario con titulo, fechas y estado validos y guardo
  Entonces el proyecto aparece en el home sin reiniciar la app

CA-15 Crear taller
  Dado un proyecto abierto como coordinador
  Cuando presiono "Nuevo taller", completo nombre, fecha futura, cupos y recinto y guardo
  Entonces el taller aparece en la lista del proyecto
  Y el asistente lo ve en su home

CA-16 Inscripcion previa
  Dado un taller con cupo disponible
  Cuando el asistente presiona "Inscribirme"
  Entonces su estado pasa a INSCRITO y el cupo se descuenta
  Y al acreditarse en puerta pasa a PRESENTE sin duplicar la fila

CA-17 Flujo completo de la nota 3
  Dado un taller creado desde la app
  Cuando el asistente se inscribe, se acredita y responde la encuesta
  Entonces el coordinador ve inscritos, presentes, encuestas y el porcentaje de participacion

CA-18 Borrado en cascada
  Dado un proyecto con talleres y encuestas
  Cuando el coordinador confirma eliminarlo
  Entonces desaparecen el proyecto, sus talleres, asistencias y encuestas
```

---

## 9. Requerimientos no funcionales

| ID | Requerimiento |
| --- | --- |
| RNF-01 | Kotlin + Android Studio, Compose + Material 3, MVVM, Room, Retrofit (stack obligatorio del programa). |
| RNF-02 | Compatible con Android 8.0 (API 26) o superior. |
| RNF-03 | Funciona sin conexion; la red solo se usa para autenticar y sincronizar. |
| RNF-04 | Operaciones de base de datos fuera del hilo principal (corrutinas + Flow). |
| RNF-05 | Areas tactiles minimas de 48x48 dp; botones principales de 52 dp de alto. |
| RNF-06 | Legible en exterior: contraste alto, tipografia amplia, tema claro y oscuro. |
| RNF-07 | Sin crashes ante QR invalido, lista vacia, usuario inexistente o falta de camara. |
| RNF-08 | Compila con `./gradlew :app:assembleDebug` y pasa `./gradlew :app:testDebugUnitTest`. |
| RNF-09 | Todo dato de prueba es ficticio; no se almacenan datos personales reales. |

---

## 10. Datos demo

| Dato | Valor |
| --- | --- |
| Coordinador | Camila Rojas (ficticio) — `coordinador@syncpass.demo` |
| Monitor | Matias Fuentes (ficticio) — `monitor@syncpass.demo` |
| Asistente | Vecina Demo (ficticio) — `vecino@syncpass.demo` |
| Clave | `demo1234` |
| Proyecto 1 | "Alfabetizacion digital para vecinos" — UV 21 Los Aromos |
| Proyecto 2 | "Huerto comunitario saludable" — UV 8 Villa Esperanza |
| Talleres | 3 (dos del proyecto 1, uno del proyecto 2) |

---

## 11. Supuestos

- Un dispositivo es operado por una persona a la vez.
- La camara es opcional: sin permiso se puede ingresar el codigo a mano.
- La ubicacion es referencial; su ausencia no impide registrar.
- El backend expone `POST api/auth/login`, `POST api/sync/lote` y el CRUD de
  `api/proyectos` / `api/eventos` (contratos en `data/remote/Api.kt`).
- En `MODO_DEMO = true` los mantenedores trabajan solo contra Room; el backend es opcional.

---

## 12. Adaptaciones respecto de la referencia del docente

| Aspecto | Referencia (`fs2-mobile`, caso "Disco") | SyncPass |
| --- | --- | --- |
| Dominio | Clases universitarias | Proyectos y talleres comunitarios |
| Rol docente | Profesor | Coordinador |
| Rol estudiante | Estudiante | Asistente |
| Rol adicional | — | Monitor/a voluntario (acredita en puerta) |
| Entidad central | Clase | Proyecto → Evento/Taller |
| Cuestionario | Preguntas en JSON | Escalas 1–5 + comentario |
| QR | `CLASE_` / `ESTUDIANTE_` | `SYNCPASS:EVENTO:` / `SYNCPASS:ASISTENTE:` |
| Ubicacion | Fuera de alcance | Validacion referencial por radio (Haversine) |
| Sincronizacion | No incluida | Cola offline + WorkManager + batch sync |
| Identidad visual | Material generico | Verde petroleo + ambar, tipografia ampliada |
