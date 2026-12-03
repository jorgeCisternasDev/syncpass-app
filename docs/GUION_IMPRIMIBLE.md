# SyncPass — guion para exponer

### 22 láminas · 18 min 35 s · defensa DFS / DAM · 4 de diciembre de 2026

**Cómo usar este guion.** Las láminas son apoyo: este texto es lo que se dice. Las frases en negrita se leen con más peso y el resto se cuenta con palabras propias. Cada sección trae su tiempo, su acumulado y el puente a la lámina siguiente. No se leen los títulos ni las viñetas de la pantalla.

**Ficha de impresión.** A4 vertical, márgenes de 2 cm, cuerpo de 11,5 pt e interlineado 1,4. Las listas van con interlineado 1,0 y 2 pt entre ítems. Sin tablas: el guion se lee de arriba abajo. Las citas van en cursiva, sin comillas latinas.

**Suma de tiempos:** 30 s + 1:05 + 40 s + 50 s + 35 s + 50 s + 10 s + 45 s + 50 s + 55 s + 40 s + 55 s + 55 s + 1:30 + 1:10 + 45 s + 50 s + 1:00 + 1:15 + 45 s + 40 s + 1:00 = **18 min 35 s**.

## Reloj sugerido

- **4:30** — requisitos cerrados. Si vas más de 40 s atrasado, salta el detalle del C1 y deja solo la frase de alcance.
- **8:45** — componentes cerrados. Si vas atrasado, cuenta el C3 web en una frase.
- **11:10** — flujo estrella cerrado. Protege este bloque: es el que se defiende.
- **13:55** — despliegue cerrado. Empieza la demo aunque te falte una frase.
- **16:10** — demo cerrada. Pasa a balance sin comentar las capturas.
- **18:35** — cierre y defensa.

Si a las 13:55 no estás en la lámina 18, recorta el balance a la mitad y no toques la demo.

---

## 1 · Portada — 0:30 (acumulado 0:30)

Buenos días. Soy Jorge y voy a presentar SyncPass, la solución con la que el CITT acredita la participación de vecinos en talleres comunitarios. No vengo a mostrar solo pantallas: **voy a contar cómo está armada, por qué tomé cada decisión y qué límites tiene hoy**. Al final hago una demostración breve y quedo disponible para las preguntas.

*Puente: parto por el cliente, porque sin su problema la arquitectura parece un capricho.*

## 2 · El cliente — 1:05 (acumulado 1:35)

El CITT es un centro de innovación que organiza talleres en sedes vecinales. La acreditación se hacía en planillas y en el peor momento: **en la puerta, con gente esperando y muchas veces sin señal**. El monitor anotaba en papel o en el teléfono, alguien transcribía después, y si dos monitores anotaban al mismo vecino quedaban dos filas para la misma persona.

Lo que el cliente necesitaba se dice en una frase: **acreditar sin internet, sincronizar cuando vuelva la señal, no duplicar y ver el avance desde un panel**. Esa frase fue el norte de todo el proyecto; cada decisión que voy a mostrar responde a una parte de ella.

*Puente: eso es lo que había. Esto es lo que construí.*

## 3 · Lo que había / lo que construí — 0:40 (acumulado 2:15)

Antes había planilla, transcripción posterior, duplicados sin control y nadie veía el avance hasta que alguien consolidaba. Con SyncPass el registro nace en el teléfono, la sincronización es idempotente, el panel tiene roles y PostgreSQL queda como fuente única. **La diferencia no es que ahora sea digital: es que el dato nace en la sede y no depende de la señal para existir.**

*Puente: esa es la promesa. Así se ve por dentro.*

## 4 · La solución — 0:50 (acumulado 3:05)

SyncPass tiene **cuatro piezas y cada una hace un solo trabajo**. La app Android acredita y guarda en Room; la API Spring Boot aplica las reglas y es la única puerta a la base; el panel React coordina proyectos, eventos y usuarios; PostgreSQL en Supabase guarda la verdad compartida.

Son tres repositorios: `syncpass-api`, `syncpass-web` y `syncpass-app`. La app y el panel **no se hablan entre sí: ambos hablan con la API**, y eso es lo que permite que la app funcione sin red sin inventar una segunda verdad.

*Puente: así está armado. Ahora, cómo llegué a ese diseño.*

## 5 · Método — 0:35 (acumulado 3:40)

Lo abordé en cinco etapas: caso y requisitos, arquitectura C4, API y reglas, panel web, y app offline con pruebas. No fue una cascada perfecta, hubo idas y vueltas. Pero el orden importó: **primero las reglas y el contrato de datos; después las pantallas**. Si hubiera empezado por la interfaz, habría tenido que rehacerla cuando cambiaron el cupo y la idempotencia.

*Puente: de ese método salieron los requisitos que mandaron el resto.*

## 6 · Requisitos — 0:50 (acumulado 4:30)

Salieron 22 requisitos funcionales y 13 no funcionales. Cuatro mandaron el diseño. Offline de verdad: crear registros sin red y subirlos después. Idempotencia: reenviar el mismo lote no puede duplicar asistencias ni encuestas. Roles: Coordinador, Monitor y Asistente, con la seguridad real en la API y no en el botón. Y cupo: un evento no acepta más gente de la que cabe, ni con dos monitores sincronizando a la vez.

**Si alguien pregunta por qué el sistema tiene esta complejidad, la respuesta es el caso, no el gusto.**

*Puente: con esas cuatro exigencias fijas, paso a la arquitectura.*

## 7 · Arquitectura C4 — 0:10 (acumulado 4:40)

Bajo un nivel y muestro la arquitectura en C4: contexto, contenedores y componentes. La idea es poder seguir el dato desde afuera hacia adentro.

*Puente: empiezo por el contexto, que es lo que el cliente sí entiende.*

## 8 · C1 Contexto — 0:45 (acumulado 5:25)

En el C1 el sistema se ve desde afuera. La persona que organiza o asiste usa el panel o la app. Dejo fuera pagos, correo real y notificaciones. Cognito está dibujado como identidad opcional: la entrega usa login local con JWT y el perfil Cognito quedó implementado como alternativa, no como dependencia. **El C1 sirve para acotar: no prometo lo que no está construido.**

*Puente: del contexto bajo a las piezas desplegables.*

## 9 · C2 Contenedores — 0:50 (acumulado 6:15)

En el C2 aparecen las piezas desplegables. **El panel React se sirve desde el mismo Spring Boot**, pero sigue siendo un front separado en código y repositorio. La app es un APK firmado. La API es un contenedor Docker que corre con usuario no root. La base es PostgreSQL administrado en Supabase, en `us-west-2`.

Las flechas son la regla: **la app y el panel solo hablan HTTPS/JSON con la API; solo la API habla JPA con la base**. Por eso hoy la API corre en Railway y mañana podría correr en una VM cambiando variables de conexión, no código.

*Puente: entro en la API, que es donde vive la regla.*

## 10 · C3 API — 0:55 (acumulado 7:10)

En el C3 de la API se ve el viaje de una petición. El `SecurityFilterChain` valida el JWT y convierte los roles; el controlador recibe el DTO y valida; el servicio aplica la regla; el repositorio consulta o escribe; Hibernate traduce a SQL; PostgreSQL guarda.

Ese dibujo responde la pregunta clásica del botón a la base: **es una cadena, no un salto**. **El controlador no conoce la base y el repositorio no conoce HTTP**, y por eso cada capa se puede probar y cambiar sin arrastrar a las otras.

*Puente: la misma disciplina se repite en el panel.*

## 11 · C3 WEB — 0:40 (acumulado 7:50)

El panel es deliberadamente simple. `App.tsx` decide la ruta con wouter y aplica el guard por rol. Las páginas son formularios y tablas, y no saben de dónde vienen los datos. `AuthProvider` guarda el token y decodifica el rol. `api.ts` es el único que conoce `VITE_API_URL`.

Si cambia la URL de la API, **se toca un solo archivo**. Y si el rol no alcanza, el guard oculta el botón, pero el backend igual responde 403: la interfaz no es la seguridad.

*Puente: en la app, esa separación es todavía más estricta.*

## 12 · C3 APP — 0:55 (acumulado 8:45)

En la app está el MVVM completo. Las pantallas muestran estado y no saben de red ni de Room. Los ViewModels tienen la lógica y exponen el estado. **Los repositorios deciden si leen de Room o de Retrofit.** WorkManager programa la sincronización.

Esa separación permite probar la lógica sin levantar la vista ni el teléfono, y responde la pregunta que más repiten: **solo la capa remota conoce HTTP; solo la capa local conoce Room**. Nadie más.

*Puente: antes del flujo principal, hay un recorrido que suele olvidarse: el del vecino que no está inscrito.*

## 13 · Identidad — 0:55 (acumulado 9:40)

Hay un recorrido que no es el del inscrito: el del vecino que llega sin avisar. **Cualquiera puede crear su cuenta** desde la app o el portal con nombre, correo y clave; la API la crea como Asistente y la app le muestra un **QR de identidad** que sirve para cualquier evento. El monitor lo escanea, la app busca o crea el participante local con ese `usuarioUuid` y lo acredita. No hace falta inscripción previa.

La regla que evita prometer de más es el cupo: si el evento está lleno, **la app bloquea el escáner antes de leer el QR** y la API vuelve a validar al sincronizar. Así el monitor no le dice que sí a alguien que ya no tiene silla.

*Puente: con la identidad resuelta, puedo mostrar el flujo que más me importa.*

## 14 · Flujo estrella — 1:30 (acumulado 11:10)

Este es el flujo que más me interesa defender. El monitor abre la app, escanea el QR o escribe el código, y acredita. Si el QR es de identidad, la app busca o crea el participante local, verifica el cupo antes de acreditar y guarda. La asistencia queda en Room con `sincronizado=0`; la app no espera a la red. WorkManager encola el envío. Cuando hay conexión, manda el lote a `POST /api/sync/lote`.

La API abre una transacción, revisa cupo, aplica idempotencia por el par evento-usuario y guarda. Si todo va bien, marca `sincronizado=1` y el panel ve el número actualizado.

Si reenvío el mismo lote, la API responde `duplicados` y no inserta otra fila. **Eso lo probé: el dashboard no cambia.** Y si se corta la conexión a mitad de camino, el lote sigue pendiente y se reintenta; como la clave es la misma, el reintento no duplica. Esa es la diferencia entre *funciona en mi notebook* y **funciona en una sede sin señal**.

*Puente: este flujo no está sostenido por suerte, sino por cuatro decisiones.*

## 15 · Decisiones — 1:10 (acumulado 12:20)

Cuatro decisiones sostienen el sistema. JWT con roles: el rol viaja firmado y la API lo exige en cada endpoint; el front solo oculta. Idempotencia: la clave es el par evento-usuario; el UUID no participa, para que un reintento no cambie la identidad. Cupo con lock: la transacción bloquea las filas del evento con `FOR UPDATE` para que dos monitores no sobrevendan. Offline-first: Room es la fuente local y la app nunca depende de la red para acreditar.

No son buenas prácticas decorativas: **cada una responde a un modo de falla concreto del caso**. Si me preguntan qué pasa si se cae la red, la respuesta es: la app sigue acreditando y la cola espera.

*Puente: hasta aquí el diseño. Ahora, qué se midió.*

## 16 · Calidad — 0:45 (acumulado 13:05)

**La calidad se mide, no se declara.** La API tiene 71 pruebas y 73,5% de cobertura de líneas; el panel, 25 pruebas y 51%; la app tiene 160 pruebas unitarias y 96,08% de cobertura de líneas (51,83% si se mide también la UI). **La rúbrica pide 30% y se cumple con margen.**

Lo que sí está cubierto es lo de más riesgo: login y roles, CRUD con 403, idempotencia del lote, cupos, transiciones y la lógica de sincronización. **Prefiero una prueba que falle a una diapositiva que mienta.**

*Puente: con eso claro, paso al despliegue y a la decisión más incómoda.*

## 17 · Despliegue — 0:50 (acumulado 13:55)

El despliegue es un contenedor Docker con usuario no root. La API y el panel salen de la misma imagen; la base es Supabase. La URL pública es `syncpass-production.up.railway.app` y el health check responde `UP`.

La rúbrica pedía una instancia EC2 y **no la usé; lo digo con claridad**: AWS Academy estaba cerrado, AWS directo exige tarjeta y la suscripción Azure del Duoc es de solo lectura. Usé un PaaS con la misma forma: contenedor, variables de entorno y PostgreSQL administrado. **La arquitectura no cambió; cambió el proveedor.** Si mañana me dan la VM, cambio la URL de la base y el destino, no el código.

*Puente: con eso dicho, paso a la demo.*

## 18 · Demo panel — 1:00 (acumulado 14:55)

Paso a la demo. Entro al panel como coordinadora con `coordinador@syncpass.cl` y clave `Coord.2026`. Muestro el dashboard: **tres proyectos, tres eventos**, usuarios, asistencias y encuestas. Abro un evento y reviso su cupo y sus participantes.

No voy a leer números de una pantalla que usted no ve; **lo que importa es que el panel muestra lo mismo que la app acaba de acreditar**. Si la demo falla, uso las capturas de esta lámina y sigo: no improviso una pantalla que no existe.

*Puente: el panel es una mitad. La otra está en el teléfono.*

## 19 · Demo home del Asistente — 1:15 (acumulado 16:10)

Ahora la app. Un vecino se registra con su correo, y su home muestra el QR de identidad, los eventos futuros y sus participaciones. Salgo, entro como monitor y acredito ese QR en el evento. La acreditación queda en Room y la cola se vacía cuando sincroniza; vuelvo al panel y la asistencia aparece.

Si el evento está lleno, la app avisa antes de escanear. Y si corto la red, **el catálogo sigue visible y la acreditación queda pendiente**; cuando vuelve, sincroniza sin duplicar. Si esto no corre en el equipo, muestro las capturas de la lámina 19 y cuento el mismo flujo.

*Puente: demo cerrada. Qué queda funcionando y qué declaro.*

## 20 · Balance — 0:45 (acumulado 16:55)

**Lo que funciona:** login y roles, autorregistro, QR de identidad, aviso de cupo lleno, catálogo offline, acreditación por QR o código, sincronización idempotente, cupos, encuestas, dashboard y cobertura móvil de 96,08%.

**Lo que declaro:** **Cognito no está en producción**, el QR con cámara física no se volvió a probar en la última publicación y el esquema usa `ddl-auto=update` en demo, no Flyway. Nada de eso lo escondo: **un sistema honesto no es el que no tiene límites, es el que los dice antes de que se los pregunten.**

*Puente: y con los límites sobre la mesa, cierro con el cliente.*

## 21 · Cierre / pitch — 0:40 (acumulado 17:35)

Cierro con el cliente. SyncPass no vende una app: **vende evidencia de participación**. El CITT acredita en la sede, sin señal, y al volver tiene el número real de asistentes, sin transcribir planillas y sin duplicados. **Una sola persona acredita y el panel consolida**; la información queda lista para informes y para justificar el financiamiento de los talleres.

La siguiente etapa es Cognito para identidad institucional, versionar el esquema y medir la cobertura móvil. Con eso, esto deja de ser una demo y pasa a ser una herramienta de operación.

*SyncPass convierte una planilla en evidencia y una sede sin señal en un punto de acreditación confiable.*

*Puente: termino con las tres respuestas que sostienen la defensa.*

## 22 · Defensa — 1:00 (acumulado 18:35)

Dejo tres respuestas listas. Primera: desde el botón hasta la base el recorrido es **Controller, Service, Repository, JPA y PostgreSQL en Supabase**; el controlador no toca la base. Segunda: **la capa que conoce HTTP es la remota de la app y `api.ts` en el panel**; ni la vista ni el ViewModel. Tercera: si se cae la red, **Room guarda con `sincronizado=0`, WorkManager reintenta y el panel no ve nada hasta que sincroniza**; si se reinicia el contenedor, Supabase es un servicio aparte y los datos sobreviven.

Quedo disponible para las preguntas.

---

**Total:** 18 min 35 s. **Margen:** 1 min 25 s hasta los 20 minutos.
