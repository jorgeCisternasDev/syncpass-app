# Exposición SyncPass — guion narrativo (15-20 min)

**Para:** defensa individual de DAM (DSY1105) y DFS (DSY1104).
**Formato:** 15-20 minutos + defensa de 2 de 3 preguntas.
**Voz:** primera persona, hablada, sin leer fichas.
**Regla:** las ideas en negrita son las que se dicen con más peso; el resto se puede contar con palabras propias.

---

## Diapositiva 1 — Portada

**Qué se ve:** SyncPass, acreditación de talleres; los dos ramos, el nombre y la fecha.

**Guion:** Buenos días. Voy a contar cómo construí **SyncPass**, una solución para que el CITT acredite la participación de vecinos en talleres comunitarios. No voy a mostrar solo pantallas: voy a contar **cómo está armada, por qué tomé cada decisión y qué aprendí al probarla**. Al final hago una breve simulación de venta al cliente y quedo disponible para las preguntas.

---

## Diapositiva 2 — El cliente y el problema

**Qué se ve:** una planilla, una fila de asistentes, una señal de wifi tachada.

**Guion:** El cliente es el CITT, un centro de innovación que organiza talleres en sedes vecinales. El problema no era “hacer una app”: era que **la acreditación se hacía en planillas y en el momento menos oportuno**. En una sede sin señal, el monitor anotaba en papel o en el teléfono; después alguien transcribía; si se caía la red, se perdía el registro; y si dos monitores anotaban al mismo vecino, quedaban dos filas para la misma persona.

Lo que el cliente necesitaba era simple de decir y difícil de hacer: **acreditar sin internet, sincronizar cuando vuelva la señal, no duplicar y poder ver el avance desde un panel**. Esa frase fue el norte de todo el proyecto.

---

## Diapositiva 3 — La solución en una frase

**Qué se ve:** cuatro cajas: app Android, API Spring Boot, panel React, PostgreSQL.

**Guion:** SyncPass tiene cuatro piezas y un gateway y **cada una hace una sola cosa**. La app Android acredita y guarda en el teléfono; la API Spring Boot aplica las reglas y es la única que toca la base; el panel React coordina proyectos, eventos y usuarios; y PostgreSQL guarda la verdad. La app y el panel **no hablan entre sí**: hablan con la API. Esa separación es lo que permite que la app funcione sin red y que el panel vea lo mismo que el teléfono.

Son **tres repositorios**: `syncpass-api`, `syncpass-web` y `syncpass-app`. No es un monolito disfrazado: cada repo se puede construir y desplegar por separado.

---

## Diapositiva 4 — Cómo lo abordé: cinco etapas

**Qué se ve:** línea de tiempo con cinco hitos.

**Guion:** Lo abordé en cinco etapas. **Primero el caso y los requisitos**: leer el caso del CITT, separar lo que era deseable de lo que era obligatorio y escribir los 25 requisitos funcionales y los 13 no funcionales. **Segundo la arquitectura**: decidir las cuatro piezas y un gateway y el flujo de datos antes de escribir código. **Tercero el backend**: API, roles, reglas, pruebas. **Cuarto el panel web**: login, dashboard, administración. **Quinto la app móvil**: Room, WorkManager, QR y sincronización.

No fue una cascada perfecta: hubo idas y vueltas. Pero **el orden importó**: primero las reglas y el contrato de datos; después las pantallas. Si hubiera empezado por la UI, habría tenido que rehacerla cuando cambiaron las reglas de cupo y de idempotencia.

---

## Diapositiva 5 — Los requisitos que mandaron

**Qué se ve:** cuatro requisitos destacados: offline, idempotencia, roles, cupos.

**Guion:** De los 25 requisitos, cuatro mandaron el diseño. **Offline de verdad**: la app tenía que crear registros sin red y subirlos después. **Idempotencia**: reenviar el mismo lote no podía duplicar asistencias ni encuestas. **Roles**: Coordinador, Monitor y Asistente, con permisos distintos; el front podía ocultar botones, pero **la seguridad real tenía que estar en la API**. **Cupos**: un evento no podía aceptar más personas de las que caben, ni siquiera con dos monitores sincronizando a la vez.

Esos cuatro requisitos explican casi toda la arquitectura. Si el profesor pregunta “¿por qué esta complejidad?”, la respuesta es: **porque el caso real la exige**.

---

## Diapositiva 6 — C4 nivel 1: contexto

**Qué se ve:** diagrama C1: persona, sistema, correo futuro, identidad opcional.

**Guion:** En el C1, el sistema se ve desde afuera. La persona que organiza o asiste a un taller usa el panel o la app. El sistema no manda correos reales ni procesa pagos; eso queda fuera. La identidad con Cognito está dibujada como opcional: **la entrega usa login local con JWT**, y el perfil Cognito quedó implementado como alternativa, no como dependencia.

Este nivel sirve para acotar: **no prometo lo que no está**. Si el cliente pide notificaciones, eso es una extensión, no una pieza escondida.

---

## Diapositiva 7 — C4 nivel 2: contenedores

**Qué se ve:** panel React, app Android, API Spring Boot, Supabase; flechas HTTPS/JSON y JPA.

**Guion:** En el C2 aparecen las piezas desplegables. El panel React se sirve desde el mismo Spring Boot, pero sigue siendo un front separado en código y en repositorio. La app Android es un APK firmado. La API es un contenedor Docker que corre con un usuario no root. La base es **PostgreSQL administrado en Supabase**, en la región `us-west-2`.

Las flechas importan: **la app y el panel solo hablan HTTPS/JSON con el gateway/API**; la API es la única que habla JPA con la base. Esa es la regla que permite cambiar el proveedor de la API sin tocar la app. Hoy la API corre en Railway; mañana podría correr en una VM de EC2 o de Azure cambiando solo las variables de conexión.

---

## Diapositiva 8 — C4 nivel 3: componentes de la API

**Qué se ve:** controllers → services → repositories → JPA; SecurityFilterChain al centro.

**Guion:** En el C3 de la API se ve el recorrido de una petición. El `SecurityFilterChain` valida el JWT y convierte los roles; el controlador recibe el DTO y valida; el servicio aplica la regla; el repositorio consulta o escribe; Hibernate traduce a SQL; PostgreSQL guarda. **El controlador no conoce la base y el repositorio no conoce HTTP**.

Ese dibujo responde la pregunta clásica: “desde este botón, ¿cómo llega el dato a la base?”. La respuesta es una cadena, no un salto: **controlador → servicio → repositorio → JPA → PostgreSQL**. Si me preguntan dónde está el controlador, el servicio o el repositorio, los puedo nombrar uno por uno.

---

## Diapositiva 9 — C4 nivel 3: componentes del panel

**Qué se ve:** App.tsx, páginas, AuthProvider, api.ts, API.

**Guion:** El panel tiene una estructura deliberadamente simple. `App.tsx` decide la ruta con wouter y aplica el guard por rol. Las páginas son formularios y tablas; **no saben de dónde vienen los datos**. `AuthProvider` guarda el token y decodifica el rol. `api.ts` es el único lugar que conoce `VITE_API_URL` y el formato de las respuestas.

Eso significa que si cambia la URL de la API, **se toca un solo archivo**. Y si el rol no alcanza, el guard oculta el botón, pero el backend igual responde `403`: la UI no es la seguridad.

---

## Diapositiva 10 — C4 nivel 3: componentes de la app

**Qué se ve:** Screens → ViewModels → Repositorios → Room/Retrofit; WorkManager.

**Guion:** En la app se ve el MVVM completo. Las pantallas muestran estado y no saben de dónde vienen los datos. Los ViewModels tienen la lógica y exponen estados. Los repositorios deciden si leen de Room o de Retrofit. **Solo la capa remota conoce HTTP; solo la capa local conoce Room**. WorkManager programa la sincronización.

Esa separación es la que permite probar la lógica sin levantar la vista ni el teléfono. Y es la que responde “¿qué capa conoce HTTP?”: **la capa remota, y nadie más**.

---

## Diapositiva 10b — El vecino también tiene identidad

**Qué se ve:** dos teléfonos: uno con la pantalla “Crear cuenta” y su QR; otro con el escáner del monitor y el aviso “Evento lleno”.

**Guion:** Hay un segundo recorrido, el del vecino que no está inscrito. **Cualquiera puede crear su cuenta** desde la app o el portal con nombre, correo y clave; la API la crea como Asistente y la app le muestra un **QR de identidad** que sirve para cualquier evento. El monitor lo escanea en la puerta; la app busca o crea el participante local con ese `usuarioUuid` y lo acredita. **No hace falta que se inscriba antes**: el sistema está hecho para el que llega sin avisar.

La regla que evita prometer de más es el cupo. Si el evento está lleno, **la app bloquea el escáner antes de leer el QR** y muestra “Evento lleno”; la API vuelve a validar el cupo al sincronizar. Así el monitor no le dice a nadie “pasa” cuando ya no hay silla.

## Diapositiva 11 — El flujo estrella: acreditar y sincronizar

**Qué se ve:** secuencia: pantalla → ViewModel → Room (`sincronizado=0`) → WorkManager → `POST /api/sync/lote` → servicio → PostgreSQL → panel.

**Guion:** Este es el flujo que más me interesa defender. El monitor abre la app, escanea el QR o ingresa el código y acredita. Si el QR es de identidad, la app busca o crea el participante local con `usuarioUuid`, **verifica el cupo antes de acreditar** y guarda. La asistencia se guarda en Room con **`sincronizado=0`**; la app no espera a la red. WorkManager encola el envío. Cuando hay conexión, manda el lote a `POST /api/sync/lote`. La API abre una transacción, revisa cupo, aplica idempotencia por `(eventoId, usuarioId)` y guarda. Si todo va bien, marca `sincronizado=1`. El panel consulta el dashboard y ve el número actualizado.

Si reenvío el mismo lote, la API responde **`duplicados`** y no inserta otra fila. Eso lo probé: el dashboard no cambia. Esa es la diferencia entre “funciona en mi laptop” y **“funciona en una sede sin señal”**.

---

## Diapositiva 12 — Las decisiones que sostienen el sistema

**Qué se ve:** cuatro decisiones: JWT y roles, idempotencia, cupo con lock, offline-first.

**Guion:** Cuatro decisiones sostienen todo. **JWT con roles**: el rol viaja firmado y la API lo exige en cada endpoint; el front solo oculta. **Idempotencia**: la clave es el par evento-usuario; el UUID no participa, para que un reintento no cambie la identidad. **Cupo con lock**: la transacción bloquea las filas del evento con `FOR UPDATE` para que dos monitores no sobrevendan. **Offline-first**: Room es la fuente local y la app nunca depende de la red para acreditar.

No son “buenas prácticas” decorativas: cada una responde a un modo de falla del caso. Si el profesor pregunta “¿qué pasa si se cae la red?”, la respuesta es: **la app sigue acreditando y la cola espera**.

---

## Diapositiva 13 — Calidad y pruebas

**Qué se ve:** tres barras: API 71 / 73,5%; web 25 / 51%; app 160 pruebas / 96,08%.

**Guion:** La calidad se mide, no se declara. La API tiene **71 pruebas y 73,5% de cobertura de líneas**; el panel tiene **25 pruebas y 51%**; la app tiene **160 pruebas unitarias y 96,08% de cobertura de líneas** (51,83% si se mide también la UI). **La rúbrica pide 30% y se cumple con margen.**

Lo que sí está cubierto es lo que más riesgo tiene: login y roles, CRUD con 403, idempotencia del lote, cupos, transiciones de estado y la lógica de sincronización. **Prefiero una prueba que falle a una diapositiva que mienta**.

---

## Diapositiva 14 — Despliegue y la decisión de infraestructura

**Qué se ve:** Dockerfile, Railway, Supabase; una nota “EC2: bloqueado por acceso”.

**Guion:** El despliegue es un contenedor Docker con usuario no root. La API y el panel salen de la misma imagen; la base es Supabase. La URL pública es `syncpass-production.up.railway.app`, y el health check responde `UP`.

La rúbrica pedía una instancia EC2. **No la usé, y quiero decirlo con claridad**: el laboratorio AWS Academy estaba cerrado, AWS directo exige tarjeta y la suscripción Azure del Duoc es de solo lectura. La alternativa fue un **PaaS con la misma forma**: contenedor, variables de entorno y PostgreSQL administrado. El `Dockerfile` no depende de Railway; si mañana me dan una VM, cambio la URL de la base y el destino, no el código. **La arquitectura no cambió; cambió el proveedor**.

---

## Diapositiva 15 — Demo

**Qué se ve:** capturas del panel y de la app; tres proyectos, tres eventos, Ana Demo 1/1.

**Guion:** La demo tiene tres proyectos y tres eventos. En el panel entro como coordinadora, veo el dashboard, los usuarios y los eventos. En la app, **un vecino se registra** con su correo, ve su **QR de identidad** y los eventos futuros; salgo y entro como monitor, escaneo o escribo ese QR, la acreditación queda en Room y la cola se vacía cuando sincroniza. Si el evento está lleno, la app avisa **antes de escanear**. Si corto la red, la app sigue mostrando el catálogo y la acreditación queda pendiente; cuando vuelve, sincroniza.

No voy a mostrar una pantalla que no exista. **Muestro el flujo completo: vecino → QR → monitor → app → API → Supabase → panel**.

---

## Diapositiva 16 — Resultados y límites

**Qué se ve:** “funciona / falta” en dos columnas.

**Guion:** Lo que funciona: login y roles, **autorregistro de Asistente**, **QR de identidad**, **aviso de cupo lleno**, catálogo offline, acreditación por QR o código, sincronización idempotente, cupos, encuestas, dashboard y **cobertura móvil de 96,08%**. Lo que falta y declaro: **Cognito no está en producción**, el QR con cámara física no se volvió a probar en la última publicación y el esquema usa `ddl-auto=update` en demo, no Flyway. Nada de eso lo escondo; está en el backlog y en la documentación.

Un sistema honesto no es el que no tiene límites: es el que **sabe cuáles tiene y los dice antes de que se los pregunten**.

---

## Diapositiva 17 — Cierre y pitch al cliente

**Qué se ve:** propuesta de valor en tres frases; próxima etapa.

**Guion:** Cierro con el cliente. SyncPass no vende una app: vende **evidencia de participación**. Con SyncPass, el CITT puede acreditar en la sede, sin señal, y al volver tener el número real de asistentes, sin transcribir planillas y sin duplicados. **Cualquier vecino puede registrarse y mostrar su QR**; el monitor lo acredita en la puerta y el panel consolida. El costo de operación baja porque **una sola persona acredita y el panel consolida**; la información queda lista para informes y para justificar el financiamiento de los talleres.

La siguiente etapa sería conectar Cognito para identidad institucional, versionar el esquema y medir la cobertura móvil. Con eso, el sistema deja de ser una demo y pasa a ser una herramienta de operación. **SyncPass convierte una planilla en evidencia y una sede sin señal en un punto de acreditación confiable**.

---

## Diapositiva 18 — Preguntas de respaldo

**Qué se ve:** tres preguntas con su respuesta de una línea: botón→base, qué capa conoce HTTP, qué pasa si se reinicia.

**Guion (solo si preguntan):** Si me piden el recorrido de un botón, lo hago en voz alta: controlador, servicio, repositorio, JPA, PostgreSQL. Si me preguntan qué capa conoce HTTP, digo la capa remota de la app y `api.ts` en el panel; ni la vista ni el ViewModel. Si me preguntan qué pasa si se reinicia el contenedor, digo que Supabase es un servicio aparte y los datos sobreviven; la app conserva la cola en Room y reintenta.

---

## Anexo — Checklist de demo (no se muestra)

1. Abrir el panel, login `coordinador@syncpass.cl / Coord.2026`.
2. Dashboard: 3 eventos, 5 usuarios, 2 asistencias, 1 encuesta.
3. Proyectos: 3; Eventos: 3.
4. App: crear una cuenta nueva de Asistente; ver el QR y los eventos futuros.
5. Salir, entrar como monitor y acreditar el QR de identidad en el evento; si está lleno, la app avisa antes de escanear.
6. Ver la cola en cero; volver al panel y ver la asistencia nueva.
7. Reenviar el lote (si se muestra): `duplicados`, sin cambio en totales.
8. Cerrar sesión y dejar el servicio en la nube; ningún proceso local queda vivo.

## Anexo — Preguntas que más riesgo tienen

- **¿Qué capa conoce HTTP?** La capa remota (`data/remote`) en la app; `api.ts` en el panel. La vista y el ViewModel no.
- **¿Dónde está el controlador, el servicio y el repositorio?** `*Controller`, `*Service`, `*Repository` en la API; el controlador no toca la base.
- **¿Cómo se evita el duplicado?** Clave `(eventoId, usuarioId)`; el servicio busca antes de insertar y cuenta `duplicados`.
- **¿Cómo se controla el cupo?** Transacción con `FOR UPDATE` sobre el evento; si está lleno, rechaza la fila nueva.
- **¿Qué pasa si se cae la red?** Room guarda con `sincronizado=0`; WorkManager reintenta; el panel no ve nada hasta que sincroniza.
- **¿Qué hizo la IA?** Leyó requisitos, propuso borradores y repitió tareas; las decisiones, la verificación y la defensa son mías. Está en `docs/USO-IA.md`.
