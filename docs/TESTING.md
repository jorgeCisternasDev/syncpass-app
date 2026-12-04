# Pruebas unitarias y cobertura — app Android

Verificación de la app: **160 pruebas unitarias** en JVM con JUnit 4 y Robolectric, sin emulador. El reporte JaCoCo se genera desde `testDebugUnitTest`; la rúbrica exige **≥ 30 % de cobertura** y el resultado actual es **96,08 % de líneas**.

## 1. Resumen

| Métrica | Resultado |
| --- | --- |
| Pruebas | **160**, 0 fallos, 15 archivos |
| Instrucciones | 92,72 % (8751/9438) |
| Ramas | 90,36 % (403/446) |
| Líneas | **96,08 %** (1323/1377) |
| Métodos | 83,67 % (415/496) |
| Clases | 98,13 % (105/107) |
| Meta de la rúbrica | ≥ 30 % de cobertura |

Fuente: `app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml` (3 de diciembre de 2026, 13:33).

## 2. Pruebas por capa

| Capa | Archivo | Pruebas | Qué cubre |
| --- | --- | --- | --- |
| ViewModels | `ViewModelsTest.kt` | 19 | Sesión, login, home, perfil, formularios y encuesta |
| ViewModels | `EventoViewModelsTest.kt` | 25 | Detalle y formulario de evento, cupos y errores |
| Repositorios | `AuthRepositoryTest.kt` | 10 | Login, registro y sesión |
| Repositorios | `EventoRepositoryTest.kt` | 26 | Catálogo, detalle, cupos y sincronización |
| Repositorios | `RegistroRepositoryTest.kt` | 6 | Acreditación y QR |
| Repositorios | `SincronizacionRepositoryTest.kt` | 4 | Cola offline e idempotencia |
| Dominio | `ReglasNegocioTest.kt` | 18 | Roles, cupos y reglas |
| Dominio | `FormulariosTest.kt` | 12 | Validaciones de formularios |
| Dominio | `ReglasTest.kt` | 8 | Reglas de negocio |
| Dominio | `ValidacionesExtraTest.kt` | 6 | Casos borde |
| Datos | `BaseDatosTest.kt` | 11 | Room, DAOs y proyecciones |
| Red | `LectorJwtTest.kt` | 5 | Claims y expiración |
| Red | `SesionStoreTest.kt` | 4 | Persistencia de sesión |
| Red | `TokenInterceptorTest.kt` | 3 | Encabezado Authorization |
| Soporte | `UbicacionProviderTest.kt` | 3 | GPS y permisos |

Total: **160 pruebas** en 15 archivos (más 3 archivos de soporte).

## 3. Cobertura JaCoCo por paquete

| Paquete | Líneas cubiertas | Cobertura |
| --- | --- | --- |
| `data/repository` | 402/430 | 93,49 % |
| `data/local` | 248/252 | 98,41 % |
| `data/remote` | 100/106 | 94,34 % |
| `ui/screens/evento` | 134/135 | 99,26 % |
| `ui/screens/proyecto` | 85/88 | 96,59 % |
| `ui/screens/home` | 46/49 | 93,88 % |
| `ui/screens/encuesta` | 44/44 | 100 % |
| `ui/screens/login` | 37/37 | 100 % |
| `ui/screens/registro` | 41/41 | 100 % |
| `ui/screens/perfil` | 16/17 | 94,12 % |

Los ViewModels viven en cada paquete de pantalla; `data/repository` concentra la lógica de acceso a datos.

## 4. Cómo regenerar

```bash
cd app
./gradlew testDebugUnitTest jacocoTestReport
```

En Windows: `.\gradlew.bat testDebugUnitTest jacocoTestReport`.

Reportes:

- HTML: `app/build/reports/jacoco/jacocoTestReport/html/index.html`
- XML: `app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml`
- JUnit: `app/build/reports/tests/testDebugUnitTest/index.html`

La configuración vive en `app/build.gradle.kts`: `enableUnitTestCoverage = true` (línea 60) y la tarea `jacocoTestReport` (línea 208).

## 5. Evidencia y límites

- Captura del reporte JaCoCo: `docs/assets/jacoco-report.png`.
- Captura del reporte JUnit: `docs/assets/junit-report.png`.
- Las 160 pruebas corren en JVM con Robolectric; no requieren emulador.
- No incluidas: pruebas instrumentadas en dispositivo, UI pixel-perfect y cámara física. Backlog: `androidTest` en equipo real.