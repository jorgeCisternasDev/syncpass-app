# SyncPass â€” guion para exponer

### 22 lÃ¡minas Â· 18 min 35 s Â· defensa DFS / DAM Â· 4 de diciembre de 2026

**CÃ³mo usar este guion.** Las lÃ¡minas son apoyo: este texto es lo que se dice. Las frases en negrita se leen con mÃ¡s peso y el resto se cuenta con palabras propias. Cada secciÃ³n trae su tiempo, su acumulado y el puente a la lÃ¡mina siguiente. No se leen los tÃ­tulos ni las viÃ±etas de la pantalla.

**Ficha de impresiÃ³n.** A4 vertical, mÃ¡rgenes de 2 cm, cuerpo de 11,5 pt e interlineado 1,4. Las listas van con interlineado 1,0 y 2 pt entre Ã­tems. Sin tablas: el guion se lee de arriba abajo. Las citas van en cursiva, sin comillas latinas.

**Suma de tiempos:** 30 s + 1:05 + 40 s + 50 s + 35 s + 50 s + 10 s + 45 s + 50 s + 55 s + 40 s + 55 s + 55 s + 1:30 + 1:10 + 45 s + 50 s + 1:00 + 1:15 + 45 s + 40 s + 1:00 = **18 min 35 s**.

## Reloj sugerido

- **4:30** â€” requisitos cerrados. Si vas mÃ¡s de 40 s atrasado, salta el detalle del C1 y deja solo la frase de alcance.
- **8:45** â€” componentes cerrados. Si vas atrasado, cuenta el C3 web en una frase.
- **11:10** â€” flujo estrella cerrado. Protege este bloque: es el que se defiende.
- **13:55** â€” despliegue cerrado. Empieza la demo aunque te falte una frase.
- **16:10** â€” demo cerrada. Pasa a balance sin comentar las capturas.
- **18:35** â€” cierre y defensa.

Si a las 13:55 no estÃ¡s en la lÃ¡mina 18, recorta el balance a la mitad y no toques la demo.

---

## 1 Â· Portada â€” 0:30 (acumulado 0:30)

Buenos dÃ­as. Soy Jorge y voy a presentar SyncPass, la soluciÃ³n con la que el CITT acredita la participaciÃ³n de vecinos en talleres comunitarios. No vengo a mostrar solo pantallas: **voy a contar cÃ³mo estÃ¡ armada, por quÃ© tomÃ© cada decisiÃ³n y quÃ© lÃ­mites tiene hoy**. Al final hago una demostraciÃ³n breve y quedo disponible para las preguntas.

*Puente: parto por el cliente, porque sin su problema la arquitectura parece un capricho.*

## 2 Â· El cliente â€” 1:05 (acumulado 1:35)

El CITT es un centro de innovaciÃ³n que organiza talleres en sedes vecinales. La acreditaciÃ³n se hacÃ­a en planillas y en el peor momento: **en la puerta, con gente esperando y muchas veces sin seÃ±al**. El monitor anotaba en papel o en el telÃ©fono, alguien transcribÃ­a despuÃ©s, y si dos monitores anotaban al mismo vecino quedaban dos filas para la misma persona.

Lo que el cliente necesitaba se dice en una frase: **acreditar sin internet, sincronizar cuando vuelva la seÃ±al, no duplicar y ver el avance desde un panel**. Esa frase fue el norte de todo el proyecto; cada decisiÃ³n que voy a mostrar responde a una parte de ella.

*Puente: eso es lo que habÃ­a. Esto es lo que construÃ­.*

## 3 Â· Lo que habÃ­a / lo que construÃ­ â€” 0:40 (acumulado 2:15)

Antes habÃ­a planilla, transcripciÃ³n posterior, duplicados sin control y nadie veÃ­a el avance hasta que alguien consolidaba. Con SyncPass el registro nace en el telÃ©fono, la sincronizaciÃ³n es idempotente, el panel tiene roles y PostgreSQL queda como fuente Ãºnica. **La diferencia no es que ahora sea digital: es que el dato nace en la sede y no depende de la seÃ±al para existir.**

*Puente: esa es la promesa. AsÃ­ se ve por dentro.*

## 4 Â· La soluciÃ³n â€” 0:50 (acumulado 3:05)

SyncPass tiene **cuatro piezas y un gateway y cada una hace un solo trabajo**. La app Android acredita y guarda en Room; la API Spring Boot aplica las reglas y es la Ãºnica puerta a la base; el panel React coordina proyectos, eventos y usuarios; PostgreSQL en Supabase guarda la verdad compartida.

Son tres repositorios: `syncpass-api`, `syncpass-web` y `syncpass-app`. La app y el panel **no se hablan entre sÃ­: ambos hablan con la API**, y eso es lo que permite que la app funcione sin red sin inventar una segunda verdad.

*Puente: asÃ­ estÃ¡ armado. Ahora, cÃ³mo lleguÃ© a ese diseÃ±o.*

## 5 Â· MÃ©todo â€” 0:35 (acumulado 3:40)

Lo abordÃ© en cinco etapas: caso y requisitos, arquitectura C4, API y reglas, panel web, y app offline con pruebas. No fue una cascada perfecta, hubo idas y vueltas. Pero el orden importÃ³: **primero las reglas y el contrato de datos; despuÃ©s las pantallas**. Si hubiera empezado por la interfaz, habrÃ­a tenido que rehacerla cuando cambiaron el cupo y la idempotencia.

*Puente: de ese mÃ©todo salieron los requisitos que mandaron el resto.*

## 6 Â· Requisitos â€” 0:50 (acumulado 4:30)

Salieron 25 requisitos funcionales y 13 no funcionales. Cuatro mandaron el diseÃ±o. Offline de verdad: crear registros sin red y subirlos despuÃ©s. Idempotencia: reenviar el mismo lote no puede duplicar asistencias ni encuestas. Roles: Coordinador, Monitor y Asistente, con la seguridad real en la API y no en el botÃ³n. Y cupo: un evento no acepta mÃ¡s gente de la que cabe, ni con dos monitores sincronizando a la vez.

**Si alguien pregunta por quÃ© el sistema tiene esta complejidad, la respuesta es el caso, no el gusto.**

*Puente: con esas cuatro exigencias fijas, paso a la arquitectura.*

## 7 Â· Arquitectura C4 â€” 0:10 (acumulado 4:40)

Bajo un nivel y muestro la arquitectura en C4: contexto, contenedores y componentes. La idea es poder seguir el dato desde afuera hacia adentro.

*Puente: empiezo por el contexto, que es lo que el cliente sÃ­ entiende.*

## 8 Â· C1 Contexto â€” 0:45 (acumulado 5:25)

En el C1 el sistema se ve desde afuera. La persona que organiza o asiste usa el panel o la app. Dejo fuera pagos, correo real y notificaciones. Cognito estÃ¡ dibujado como identidad opcional: la entrega usa login local con JWT y el perfil Cognito quedÃ³ implementado como alternativa, no como dependencia. **El C1 sirve para acotar: no prometo lo que no estÃ¡ construido.**

*Puente: del contexto bajo a las piezas desplegables.*

## 9 Â· C2 Contenedores â€” 0:50 (acumulado 6:15)

En el C2 aparecen las piezas desplegables. **El panel React se sirve desde el mismo Spring Boot**, pero sigue siendo un front separado en cÃ³digo y repositorio. La app es un APK firmado. La API es un contenedor Docker que corre con usuario no root. La base es PostgreSQL administrado en Supabase, en `us-west-2`.

Las flechas son la regla: **la app y el panel solo hablan HTTPS/JSON con la API; solo la API habla JPA con la base**. Por eso hoy la API corre en Railway y maÃ±ana podrÃ­a correr en una VM cambiando variables de conexiÃ³n, no cÃ³digo.

*Puente: entro en la API, que es donde vive la regla.*

## 10 Â· C3 API â€” 0:55 (acumulado 7:10)

En el C3 de la API se ve el viaje de una peticiÃ³n. El `SecurityFilterChain` valida el JWT y convierte los roles; el controlador recibe el DTO y valida; el servicio aplica la regla; el repositorio consulta o escribe; Hibernate traduce a SQL; PostgreSQL guarda.

Ese dibujo responde la pregunta clÃ¡sica del botÃ³n a la base: **es una cadena, no un salto**. **El controlador no conoce la base y el repositorio no conoce HTTP**, y por eso cada capa se puede probar y cambiar sin arrastrar a las otras.

*Puente: la misma disciplina se repite en el panel.*

## 11 Â· C3 WEB â€” 0:40 (acumulado 7:50)

El panel es deliberadamente simple. `App.tsx` decide la ruta con wouter y aplica el guard por rol. Las pÃ¡ginas son formularios y tablas, y no saben de dÃ³nde vienen los datos. `AuthProvider` guarda el token y decodifica el rol. `api.ts` es el Ãºnico que conoce `VITE_API_URL`.

Si cambia la URL de la API, **se toca un solo archivo**. Y si el rol no alcanza, el guard oculta el botÃ³n, pero el backend igual responde 403: la interfaz no es la seguridad.

*Puente: en la app, esa separaciÃ³n es todavÃ­a mÃ¡s estricta.*

## 12 Â· C3 APP â€” 0:55 (acumulado 8:45)

En la app estÃ¡ el MVVM completo. Las pantallas muestran estado y no saben de red ni de Room. Los ViewModels tienen la lÃ³gica y exponen el estado. **Los repositorios deciden si leen de Room o de Retrofit.** WorkManager programa la sincronizaciÃ³n.

Esa separaciÃ³n permite probar la lÃ³gica sin levantar la vista ni el telÃ©fono, y responde la pregunta que mÃ¡s repiten: **solo la capa remota conoce HTTP; solo la capa local conoce Room**. Nadie mÃ¡s.

*Puente: antes del flujo principal, hay un recorrido que suele olvidarse: el del vecino que no estÃ¡ inscrito.*

## 13 Â· Identidad â€” 0:55 (acumulado 9:40)

Hay un recorrido que no es el del inscrito: el del vecino que llega sin avisar. **Cualquiera puede crear su cuenta** desde la app o el portal con nombre, correo y clave; la API la crea como Asistente y la app le muestra un **QR de identidad** que sirve para cualquier evento. El monitor lo escanea, la app busca o crea el participante local con ese `usuarioUuid` y lo acredita. No hace falta inscripciÃ³n previa.

La regla que evita prometer de mÃ¡s es el cupo: si el evento estÃ¡ lleno, **la app bloquea el escÃ¡ner antes de leer el QR** y la API vuelve a validar al sincronizar. AsÃ­ el monitor no le dice que sÃ­ a alguien que ya no tiene silla.

*Puente: con la identidad resuelta, puedo mostrar el flujo que mÃ¡s me importa.*

## 14 Â· Flujo estrella â€” 1:30 (acumulado 11:10)

Este es el flujo que mÃ¡s me interesa defender. El monitor abre la app, escanea el QR o escribe el cÃ³digo, y acredita. Si el QR es de identidad, la app busca o crea el participante local, verifica el cupo antes de acreditar y guarda. La asistencia queda en Room con `sincronizado=0`; la app no espera a la red. WorkManager encola el envÃ­o. Cuando hay conexiÃ³n, manda el lote a `POST /api/sync/lote`.

La API abre una transacciÃ³n, revisa cupo, aplica idempotencia por el par evento-usuario y guarda. Si todo va bien, marca `sincronizado=1` y el panel ve el nÃºmero actualizado.

Si reenvÃ­o el mismo lote, la API responde `duplicados` y no inserta otra fila. **Eso lo probÃ©: el dashboard no cambia.** Y si se corta la conexiÃ³n a mitad de camino, el lote sigue pendiente y se reintenta; como la clave es la misma, el reintento no duplica. Esa es la diferencia entre *funciona en mi notebook* y **funciona en una sede sin seÃ±al**.

*Puente: este flujo no estÃ¡ sostenido por suerte, sino por cuatro decisiones.*

## 15 Â· Decisiones â€” 1:10 (acumulado 12:20)

Cuatro decisiones sostienen el sistema. JWT con roles: el rol viaja firmado y la API lo exige en cada endpoint; el front solo oculta. Idempotencia: la clave es el par evento-usuario; el UUID no participa, para que un reintento no cambie la identidad. Cupo con lock: la transacciÃ³n bloquea las filas del evento con `FOR UPDATE` para que dos monitores no sobrevendan. Offline-first: Room es la fuente local y la app nunca depende de la red para acreditar.

No son buenas prÃ¡cticas decorativas: **cada una responde a un modo de falla concreto del caso**. Si me preguntan quÃ© pasa si se cae la red, la respuesta es: la app sigue acreditando y la cola espera.

*Puente: hasta aquÃ­ el diseÃ±o. Ahora, quÃ© se midiÃ³.*

## 16 Â· Calidad â€” 0:45 (acumulado 13:05)

**La calidad se mide, no se declara.** La API tiene 71 pruebas y 73,5% de cobertura de lÃ­neas; el panel, 25 pruebas y 51%; la app tiene 160 pruebas unitarias y 96,08% de cobertura de lÃ­neas (51,83% si se mide tambiÃ©n la UI). **La rÃºbrica pide 30% y se cumple con margen.**

Lo que sÃ­ estÃ¡ cubierto es lo de mÃ¡s riesgo: login y roles, CRUD con 403, idempotencia del lote, cupos, transiciones y la lÃ³gica de sincronizaciÃ³n. **Prefiero una prueba que falle a una diapositiva que mienta.**

*Puente: con eso claro, paso al despliegue y a la decisiÃ³n mÃ¡s incÃ³moda.*

## 17 Â· Despliegue â€” 0:50 (acumulado 13:55)

El despliegue es un contenedor Docker con usuario no root. La API y el panel salen de la misma imagen; la base es Supabase. La URL pÃºblica es `syncpass-production.up.railway.app` y el health check responde `UP`.

La rÃºbrica pedÃ­a una instancia EC2 y **no la usÃ©; lo digo con claridad**: AWS Academy estaba cerrado, AWS directo exige tarjeta y la suscripciÃ³n Azure del Duoc es de solo lectura. UsÃ© un PaaS con la misma forma: contenedor, variables de entorno y PostgreSQL administrado. **La arquitectura no cambiÃ³; cambiÃ³ el proveedor.** Si maÃ±ana me dan la VM, cambio la URL de la base y el destino, no el cÃ³digo.

*Puente: con eso dicho, paso a la demo.*

## 18 Â· Demo panel â€” 1:00 (acumulado 14:55)

Paso a la demo. Estoy en el panel como coordinadora; el dashboard muestra **tres proyectos, tres eventos**, asistencias y encuestas. Paso por usuarios, abro eventos y reviso el cupo del taller; tambiÃ©n recorro proyectos.

No voy a leer nÃºmeros de una pantalla que usted no ve; **lo que importa es que el panel muestra lo mismo que la app acaba de acreditar**. Si la demo falla, uso las capturas de esta lÃ¡mina y sigo: no improviso una pantalla que no existe.

*Puente: el panel es una mitad. La otra estÃ¡ en el telÃ©fono.*

## 19 Â· Demo home del Asistente â€” 1:15 (acumulado 16:10)

Ahora la app. Un vecino se registra con su correo, y su home muestra el QR de identidad, los eventos futuros y sus participaciones. Salgo, entro como monitor y acredito ese QR en el evento. La acreditaciÃ³n queda en Room y la cola se vacÃ­a cuando sincroniza; vuelvo al panel y la asistencia aparece.

Si el evento estÃ¡ lleno, la app avisa antes de escanear. Y si corto la red, **el catÃ¡logo sigue visible y la acreditaciÃ³n queda pendiente**; cuando vuelve, sincroniza sin duplicar. Si esto no corre en el equipo, muestro las capturas de la lÃ¡mina 19 y cuento el mismo flujo.

*Puente: demo cerrada. QuÃ© queda funcionando y quÃ© declaro.*

## 20 Â· Balance â€” 0:45 (acumulado 16:55)

**Lo que funciona:** login y roles, autorregistro, QR de identidad, aviso de cupo lleno, catÃ¡logo offline, acreditaciÃ³n por QR o cÃ³digo, sincronizaciÃ³n idempotente, cupos, encuestas, dashboard y cobertura mÃ³vil de 96,08%.

**Lo que declaro:** **Cognito no estÃ¡ en producciÃ³n**, el QR con cÃ¡mara fÃ­sica no se volviÃ³ a probar en la Ãºltima publicaciÃ³n y el esquema usa `ddl-auto=update` en demo, no Flyway. Nada de eso lo escondo: **un sistema honesto no es el que no tiene lÃ­mites, es el que los dice antes de que se los pregunten.**

*Puente: y con los lÃ­mites sobre la mesa, cierro con el cliente.*

## 21 Â· Cierre / pitch â€” 0:40 (acumulado 17:35)

Cierro con el cliente. SyncPass no vende una app: **vende evidencia de participaciÃ³n**. El CITT acredita en la sede, sin seÃ±al, y al volver tiene el nÃºmero real de asistentes, sin transcribir planillas y sin duplicados. **Una sola persona acredita y el panel consolida**; la informaciÃ³n queda lista para informes y para justificar el financiamiento de los talleres.

La siguiente etapa es Cognito para identidad institucional, versionar el esquema y medir la cobertura mÃ³vil. Con eso, esto deja de ser una demo y pasa a ser una herramienta de operaciÃ³n.

*SyncPass convierte una planilla en evidencia y una sede sin seÃ±al en un punto de acreditaciÃ³n confiable.*

*Puente: termino con las tres respuestas que sostienen la defensa.*

## 22 Â· Defensa â€” 1:00 (acumulado 18:35)

Dejo tres respuestas listas. Primera: desde el botÃ³n hasta la base el recorrido es **Controller, Service, Repository, JPA y PostgreSQL en Supabase**; el controlador no toca la base. Segunda: **la capa que conoce HTTP es la remota de la app y `api.ts` en el panel**; ni la vista ni el ViewModel. Tercera: si se cae la red, **Room guarda con `sincronizado=0`, WorkManager reintenta y el panel no ve nada hasta que sincroniza**; si se reinicia el contenedor, Supabase es un servicio aparte y los datos sobreviven.

Quedo disponible para las preguntas.

---

**Total:** 18 min 35 s. **Margen:** 1 min 25 s hasta los 20 minutos.

