# Guion de demostracion (5–7 minutos)

Orden pensado para mostrar el caso completo sin cortes. Todo con datos ficticios.

## Antes de empezar

- Telefono real con la app instalada (`adb install -r app/build/outputs/apk/debug/app-debug.apk`).
- Dos sesiones: una en el telefono (monitor/coordinador) y una en el emulador (asistente), o cerrar y
  abrir sesion en el mismo equipo.
- Red en modo avion durante los pasos 3 y 4, para demostrar offline.

## 1. Ingreso y diferenciacion por rol (1 min)

1. Entrar con `coordinador@syncpass.demo` / `demo1234`.
2. Mostrar el home: proyectos comunitarios, estado, area tematica, unidad vecinal.
3. Cerrar sesion y entrar con `vecino@syncpass.demo`: el home cambia a "mis talleres" con estado
   PRESENTE/PENDIENTE y el boton de escaneo.

**Que decir:** el rol no se elige en la UI; viene de los grupos del JWT (o de la base local en modo
demo) y decide el grafo completo.

## 2. Mostrar el QR del taller (1 min)

1. Con el coordinador: proyecto → taller → "Mostrar QR del taller".
2. Mostrar que el contenido es `SYNCPASS:EVENTO:{id}` y que se imprime como texto.

## 3. Acreditar en puerta sin red (2 min)

1. Activar modo avion.
2. Con el monitor: taller → "Acreditar escaneando QR" → escanear el QR personal del asistente
   (perfil → "Mostrar mi QR personal").
3. Mostrar la confirmacion y el contador de acreditados actualizado al instante.
4. Escanear otra vez al mismo asistente: "ya estaba acreditado" (RN-03).
5. Escanear un QR ajeno: error controlado, la app no se cierra (CA-08).

**Que decir:** el registro nace con `sincronizado = false`; la validacion por ubicacion queda en
"a revisar" si no hay coordenada.

## 4. Encuesta inmediata (1 min)

1. Con el asistente: taller → "Responder encuesta" (habilitado solo si esta acreditado).
2. Marcar 5 y 4, escribir un comentario, guardar.
3. Volver al detalle como coordinador: la encuesta aparece con estrellas y el promedio se actualiza.

**Que decir:** es el punto que el caso mide (de 15 % a mas de 65 % de respuesta), porque se responde
en terreno y no por correo dias despues.

## 5. Sincronizacion (1 min)

1. Desactivar modo avion.
2. Home o Perfil → "Sincronizar ahora".
3. Mostrar como los registros pasan de "Local" a "Sincronizado" y la cola queda en cero.

**Que decir:** en modo demo la confirmacion es simulada y la UI lo declara; con `MODO_DEMO = false`
el mismo boton hace `POST api/sync/lote` contra el backend Spring Boot. WorkManager repite la subida
sola al recuperar red.

## 6. Cierre (30 s)

1. Perfil: datos, roles, identificador sintetico, QR personal, logout.
2. Mostrar que al cerrar sesion el back stack queda limpio (no se vuelve atras).

## Preguntas que conviene tener respondidas

| Pregunta probable | Respuesta corta |
| --- | --- |
| ¿Por que Room y no solo memoria? | El caso exige cero perdida de evidencia sin senal; Room da transacciones y consultas reactivas. |
| ¿Como evitan acreditar dos veces? | PK compuesta (`eventoId`, `usuarioId`) en `asistencias`: lo garantiza el motor. |
| ¿Que pasa si no hay GPS? | Se registra igual con `validado = false`; se revisa despues. Nunca se pierde la marcacion. |
| ¿Donde esta la logica de negocio? | En los repositories, no en pantallas ni ViewModels. |
| ¿Que cambian para el backend real? | `API_BASE_URL` y `MODO_DEMO = false` en `app/build.gradle.kts`. |
| ¿Que no alcanzamos a hacer? | Alta/edicion de proyectos desde la app, migraciones de Room y reportes exportables. |
