# Coherencia técnica y uso controlado de IA — /docs

Este documento audita la documentación contra el código, la base y el servicio en vivo. La regla es simple: **ninguna afirmación entra a /docs sin una fuente verificable**. Los documentos históricos se marcan como históricos; las copias de DAM se sincronizan desde esta fuente.

## Regla de evidencia

1. Cada URL, endpoint o cifra se contrasta con el repositorio, un test, una consulta o el servicio en vivo.
2. Los números se recalculan; una contradicción se corrige en el mismo commit.
3. Cada afirmación tiene archivo y línea; si no se puede probar, se elimina o se declara como límite.
4. No se inventan features, roles, endpoints ni URLs. Cognito es perfil alternativo; el gateway está desplegado; EC2 no se usó.
5. No se escriben secretos, tokens ni contraseñas en /docs.

## Matriz de coherencia

| Afirmación | Fuente | Verificación |
| --- | --- | --- |
| 25 RF, 13 RNF y 16 CU | `ALCANCE.md` | Tablas RF-01..25, RNF-01..13, CU-01..16. |
| 6 flujos principales | `ALCANCE.md` | Sección 5; login, proyecto/evento, offline, sync, encuesta y QR. |
| 6 tablas y 19 filas | PostgreSQL Supabase | Consulta directa a `public`: usuarios, proyectos, eventos, asistencias, encuestas, usuario_roles. |
| 3 roles: Coordinador, Monitor, Asistente | `AuthService`, `usuario_roles` | `ROLES_VALIDOS` y 5 asignaciones en la base. |
| 25 tests web / 55,3 % líneas | `npm run test:coverage` | 9 archivos, 0 fallos; reporte de cobertura. |
| 71 tests API / 73,5 % líneas | `gradlew test` + JaCoCo | Reporte de la API. |
| 160 tests Android | `gradlew testDebugUnitTest` | Reporte de la app. |
| Gateway real en Railway | `gateway` service | `/gw/health` y `/api/health` responden 200. |
| Panel React con Mantine y Atomic Design | `syncpass-web` | `package.json`, `src/ui/*`, build y tests. |
| C4 C1/C2/C3 | `ARQUITECTURA.md` | C1 contexto, C2 contenedores, C3 API/gateway/web/app. |
| Cognito como perfil alternativo | `application.yml`, health | `authMode: local` en vivo; perfil `cognito` documentado. |
| EC2 no usado | `ARQUITECTURA.md`, README raíz | Decisión y motivo documentados. |

## Contradicciones corregidas

- **22 RF → 25 RF** en `USO-IA.md` y `EXPOSICION.md`.
- **22 tests web → 25** y **51 % → 55,3 %** en `pruebas-web.md`, README y `USO-IA.md`.
- **`syncpass-mvp` → `syncpass-app`** en el contexto y `USO-IA.md`.
- **Rutas viejas de la web → `src/app`, `src/data`, `src/domain`, `src/ui`** en `DEFENSA.md`, `MOCKUPS.md` y `vistas-navegacion.md`.
- **API Gateway opcional → gateway desplegado** en el C2 y el README.
- **CSS propio → Mantine 9 + Atomic Design** en la documentación del panel.
- **C4 desactualizado → C1/C2/C3 con gateway, panel y app actuales**.
- El documento `ARQUITECTURA-historica.md` queda marcado como histórico y no se usa como fuente vigente.

## Uso controlado de IA

| Etapa | Control |
| --- | --- |
| Pedir | Contexto explícito: requisitos, contrato, código y criterio de aceptación. |
| Generar | La IA propone; no decide alcance ni publica. |
| Verificar | Test, build, petición HTTP, consulta o lectura de la línea exacta. |
| Corregir | Si una URL/cifra no cuadra, se corrige el documento y el código. |
| Firmar | Una persona revisa, elige y responde por la entrega. |

## Verificación reproducible

- Web: `npm test` (25/25), `npm run test:coverage` (55,3 % líneas), `npm run build`.
- API: `gradlew test` (71), JaCoCo 73,5 %.
- App: `gradlew testDebugUnitTest` (160).
- En vivo: `/api/health`, `/gw/health`, login y panel.
- Base: consulta a `information_schema.tables` y conteos por tabla.

## Límites declarados

- No hay E2E de navegador (Playwright/Cypress).
- La lectura de QR con cámara física no se revalidó en la última publicación.
- Railway puede dormir sin tráfico; Supabase conserva los datos.
- La documentación de DAM es una copia sincronizada; la fuente es este repositorio.