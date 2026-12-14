# Reporte de pruebas y cobertura — ReSEM

**Revalidación Android JVM/backend:** 14 de diciembre de 2026, hora local (Chile). **Última instrumentación completa:** 13 de diciembre de 2026.  
**Base:** Android `app` + backend `backend`; rama debug y SQLite de archivo en la prueba de concurrencia.

## Resultado de tests

| Suite | Tests | Aprobados | Fallidos | Omitidos | Evidencia |
|---|---:|---:|---:|---:|---|
| Android JVM (`testDebugUnitTest`) | 79 | 79 | 0 | 0 | 14/12; `app/build/test-results/testDebugUnitTest/` |
| Android instrumentados (Pixel 5 API 30) | 4 | 4 | 0 | 0 | Última ejecución completa 13/12; ADB sigue `offline` el 14/12 |
| Backend Spring Boot | 33 | 33 | 0 | 0 | 14/12; `backend/build/test-results/test/` |
| **Total reciente JVM** | **112** | **112** | **0** | **0** | 79 Android JVM + 33 backend; no incluye instrumentadas antiguas |

El 14/12 se ejecutaron `:androidLogicCoverage`, `:backend:test --rerun-tasks`, `:app:assembleDebug` y `:backend:bootJar`: 79/79 pruebas Android JVM y 33/33 backend, cero fallos/errores/omitidos; compilaciones exitosas. Las pruebas nuevas cubren ViewModels, repositorios, cuatro roles, perfil, recuperación de contraseña, token de un uso e invalidación de sesiones. No se repitieron las cuatro instrumentadas: ADB reporta `emulator-5554 offline`, así que no se presenta una corrida instrumentada actual.

## Error actual al ejecutar `app`

En la comprobación del 14/12, `adb devices -l` reportó `emulator-5554 offline` aunque el proceso del Pixel siga activo. `adb reconnect offline` no lo recuperó y el apagado ordenado vía ADB excedió el tiempo de espera; una consulta posterior siguió mostrando `offline`. No se borraron datos ni se lanzó otro AVD; no se intentó instalar durante este diagnóstico. `:app:assembleDebug` y las pruebas Kotlin compilaron correctamente, pero eso no demuestra que Android Studio pueda comunicarse con el emulador. `Error running 'app'` coincide con el transporte ADB caído; para descartar un segundo problema se necesita el log completo después de que `adb devices -l` muestre `device`.

## Validación visual manual entre roles

En el emulador Pixel 5 API 30 se inició sesión como `ALUMNO` y `ADMIN` usando la app debug conectada al backend local. El alumno envió “Hola prueba de chat”; administración respondió “Respuesta demo al alumno”, y ambos mensajes con sus remitentes se observaron desde la sesión del alumno y la de administración.

Desde la bandeja de administración se aprobó la reserva demo de `Cancha de Fútbol 1` del 15/12/2026, 19:00–20:00. Desapareció de la pestaña `Pendientes`, aumentó el contador `Aprobadas` y, al volver a iniciar sesión como alumno, `Mis Reservas` mostró esa reserva con estado `Aprobada`. **La validación cambió el estado persistido de esa reserva demo**; no se revirtió. También se rechazó desde administración una solicitud de prueba para la misma cancha, 16/12/2026, 18:00–19:00; administración mostró `RECHAZADA`, el alumno la vio como `Rechazada` y la disponibilidad regresó a 12/12 cupos. Esta validación cambió y conserva el registro como rechazado.

No se probó visualmente la cancelación del alumno ni el refresco automático sin cerrar/reabrir la sesión. Los cambios entre roles se confirmaron tras recargar/iniciar sesión; esto no demuestra actualización en tiempo real ni el sondeo mientras la pantalla permanece abierta. Las capturas fueron inspeccionadas durante la sesión, pero no se incorporaron como artefactos permanentes al repositorio.

## Docker y persistencia

El contenedor `app2-backend-1` estaba activo y publicaba `127.0.0.1:8080`; `GET /api/v1/health` respondió `UP`. `docker compose config --quiet` pasó y la inspección confirmó el volumen `app2_resem-data` montado en `/data`. Los logs consultados de los últimos diez minutos no tenían salida.

Se reinició el contenedor (sin borrar ni recrear el volumen). El backend volvió a `UP`; la lista de 14 recintos mantuvo la misma huella SHA-256 antes y después, y la consulta autenticada de reservas del alumno recuperó 4 registros (3 `APROBADA`, 1 `RECHAZADA`). La comprobación no creó, canceló ni modificó reservas.

En la revalidación del 13/12/2026 se corrigió el Dockerfile para copiar `buildSrc` y el `.dockerignore` para excluir solo directorios de salida conocidos; el patrón genérico anterior también ocultaba el paquete fuente Java `build`. El primer build limpio expuso ese `NO-SOURCE`; tras corregirlo, el siguiente compiló `buildSrc:compileJava` y creó el jar del plugin, pero BuildKit se desconectó con `rpc error ... EOF` antes de finalizar. `docker info` y `docker ps` después no pudieron conectar al pipe de Docker Desktop, así que no se pudo confirmar el estado actual del contenedor ni dar por construida la imagen. Como comprobación independiente, `:backend:bootJar` local pasó en 16 s. No se ordenó reiniciar Docker ni se tocaron volúmenes.

En la revisión posterior se ejecutó `gradlew help --rerun-tasks --no-configuration-cache`: Gradle reconstruyó `buildSrc`, produjo el descriptor y cargó el plugin (`BUILD SUCCESSFUL`). `jar tf buildSrc\build\libs\buildSrc.jar` mostró `CoverageSummaryPlugin.class` y `META-INF/gradle-plugins/com.sebatrejo.resem.coverage-summary.properties`. Este control local no resuelve el build Docker: Docker Desktop sigue sin exponer el pipe del motor en esta sesión y no se modificó el Dockerfile basándose en un fallo no reproducido localmente.

El 14/12/2026 se volvió a ejecutar `docker info --format '{{.ServerVersion}}'`; falló con `failed to connect to the docker API` porque no existe `npipe:////./pipe/dockerDesktopLinuxEngine`. No se reinició Docker ni se tocaron contenedores o volúmenes.

La revisión final `git diff --check` mantiene dos avisos locales: una línea vacía al final de `app/src/main/java/com/sebatrejo/resem/ui/screens/AdminHomeScreen.kt` y conversión LF/CRLF en `app/src/debug/AndroidManifest.xml`. Se dejó intacto ese contenido para no alterar cambios locales preexistentes.

## Servicio externo Open-Meteo

Una petición real desde el PC, usando coordenadas de Santiago y los parámetros de `WeatherRepository`, respondió correctamente con zona `America/Santiago` y los ocho campos actuales solicitados. Esto verifica el endpoint y la red del PC, no la ejecución del `WeatherApi` ni la presentación del clima en la pantalla del emulador.

## Release y firma

`:app:assembleRelease` y `:backend:bootJar` finalizaron correctamente. El APK generado es `app/build/outputs/apk/release/app-release-unsigned.apk`, de 10.938.125 bytes, SHA-256 `F37F656ECD91BBE715D43D4BF8682B558A522F156088EC058EDB7C8FA690D1F9`. `aapt dump badging` confirmó el paquete `com.sebatrejo.resem`, versión `1.0`, `minSdk 24` y `targetSdk 37`.

Se añadió a `app/build.gradle.kts` un `signingConfig` que obtiene ruta, alias y contraseñas únicamente de variables de entorno locales (`RESEM_STORE_FILE`, `RESEM_STORE_PASSWORD`, `RESEM_KEY_ALIAS`, `RESEM_KEY_PASSWORD`). El propietario generó un keystore local con alias `resem-release`; no se copió al repositorio ni se registró ninguna contraseña. `:app:assembleDebug` pasó tras el cambio. Sin variables de firma, `:app:validateSigningRelease` falla con `Keystore file not set for signing config release`, evitando producir silenciosamente un release sin firmar.

La firma real, `apksigner verify` y la instalación del APK release siguen pendientes, porque las credenciales deben ingresarse localmente. También falta acordar una configuración de conexión segura para release: el valor base predeterminado es `http://10.0.2.2:8080/`, mientras la autorización de HTTP claro solo está en el manifest `debug`; no se afirma que el release pueda conectarse al backend local. El certificado local contiene `C=SL` como dato identificativo; no impide firmar, aunque no corresponde al código de país de Chile. La EFT DSY1105 2025 menciona entregar el `.jks`; por seguridad, la llave privada no se subirá a GitHub y debe acordarse con el docente una entrega privada/segura.

La llave ubicada en `Documents\resem-release.jks` no debe usarse: su contraseña se compartió en la conversación y debe considerarse comprometida. Hay que crear otra llave con contraseña distinta antes de firmar; el archivo nuevo debe permanecer fuera del repositorio.

## Revalidaciones posteriores

El 13/12/2026 se inició otra ejecución de 42 pruebas Android JVM, 19 backend y las instrumentadas. Los XML nuevos de JVM y backend registraron 42/42 y 19/19, con cero fallos, errores u omisiones. La ejecución completa agotó el límite de 20 minutos mientras `:app:connectedDebugAndroidTest` corría y no produjo un XML nuevo de instrumentación. Un segundo intento se detuvo durante `:backend:compileTestJava` por falta de memoria nativa; en ese momento quedaba aproximadamente 1,1 GB de memoria física disponible. Por tanto, esto no cuenta como una nueva ejecución completa de las tres suites; se conserva como evidencia separada de la corrida completa previa (65/65).

El emulador siguió apareciendo como conectado en `adb devices`, pero las llamadas `adb shell` y `adb logcat` no respondieron dentro del límite de espera. No se reinició el emulador ni Docker ni se modificaron datos de la aplicación.

El 14/12 se ejecutaron `:androidLogicCoverage`, `:backend:test --rerun-tasks`, `:app:assembleDebug` y `:backend:bootJar`; 79 tests Android JVM y 33 backend pasaron, y ambos builds finalizaron. Se regeneraron Kover Android JVM y JaCoCo backend. No se repitió instrumentación: `adb devices` mostró el Pixel `offline`; tampoco se generó un `:coverageSummary` nuevo porque depende del reporte instrumentado. Docker config había pasado, pero no se pudo consultar el motor/ejecutar rebuild por la ausencia del pipe de Docker Desktop.

## Cobertura

Los reportes Android JVM y backend se regeneraron el 14/12 desde las suites actuales. Los porcentajes se calcularon de los contadores XML `LINE` y `BRANCH`, sin exclusiones personalizadas ni pruebas vacías.

| Módulo / tipo | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Android JVM (módulo completo) | 17,33 % (585/3.375) | 20,75 % (271/1.306) |
| Android instrumentado (dato anterior, no regenerado) | 8,0 % (221/2.777) | 4,6 % (49/1.055) |
| Backend | 91,64 % (592/646) | 72,68 % (141/194) |
| **Agregado ponderado Android JVM + backend** | **29,27 % (1.177/4.021)** | **27,47 % (412/1.500)** |
| **Android `ViewModel`/`Repository` (19 clases; `:androidLogicCoverage`)** | **98,44 % (189/192)** | **91,14 % (72/79)** |

El agregado suma Android JVM y backend, cuyos archivos fuente son módulos distintos. **No suma Android instrumentado**: su denominador vuelve a incluir las mismas clases Android y combinarlo con la suite JVM duplicaría líneas/ramas. El agregado global no alcanza 80 %; `:androidLogicCoverage` selecciona las clases del paquete `ui/viewmodel` y las clases cuyo nombre termina en `Repository`, y mide su cobertura combinada. No incluye pantallas/UI fuera de ese alcance ni se presenta como cobertura global académica.

La EFT DSY1105 de 2025 —confirmada como aplicable por el usuario— pide ≥80 % de lógica con énfasis en ViewModel/Repository; el scope Android medido arriba supera el objetivo de líneas y ramas. El agregado de todo Android JVM+backend queda bajo 80 %, por lo que se reporta aparte y no se confunde con el criterio de lógica.

## Cómo reproducir

Desde PowerShell en `ReservaEM/app2`:

```powershell
.\gradlew.bat :app:createDebugUnitTestCoverageReport
.\gradlew.bat :androidLogicCoverage
.\gradlew.bat :app:createDebugAndroidTestCoverageReport
.\gradlew.bat :backend:jacocoTestReport
.\gradlew.bat :coverageSummary
```

La tarea `:androidLogicCoverage` no requiere emulador: regenera Kover JVM y reporta 19 clases `ViewModel`/`Repository`. `:coverageSummary` depende además de instrumentación y necesita un emulador conectado; la tarea `:app:testAllSuites` no está disponible en la versión efectiva del plugin, por eso las suites Android se ejecutan por separado.

| Informe | HTML | XML |
|---|---|---|
| Android JVM | `app/build/reports/coverage/test/debug/index.html` | `app/build/reports/coverage/test/debug/report.xml` |
| Android instrumentado | `app/build/reports/coverage/androidTest/debug/connected/index.html` | `app/build/reports/coverage/androidTest/debug/connected/report.xml` |
| Backend | `backend/build/reports/jacoco/test/html/index.html` | `backend/build/reports/jacoco/test/jacocoTestReport.xml` |

## Límites y pendientes

- Si se reciben instrucciones adicionales de Parciales 4/5, comprobar si cambian el alcance de la métrica EFT; la pauta EFT 2025 ya fue confirmada como aplicable.
- Ampliar tests de lógica/Android según clases de menor cobertura y validar las nuevas pantallas en el emulador; la cobertura global del módulo Android no es 80 % aunque el scope ViewModel/Repository sí lo supera.
- El chat bidireccional, la aprobación y el rechazo se verificaron visualmente entre ambos roles en el emulador; queda pendiente probar cancelación visual, refresco automático sin reingreso y la comunicación con Open-Meteo real. Los estados de reserva se confirmaron tras recargar la sesión, no en tiempo real.
- La prueba concurrente usa SQLite de archivo, un pool de una conexión y una sola instancia/JVM; no demuestra coordinación entre varios procesos o contenedores.
- El release está configurado para leer credenciales desde el entorno, pero aún no se generó/verificó/instaló un APK firmado; falta resolver también su endpoint y política de transporte.