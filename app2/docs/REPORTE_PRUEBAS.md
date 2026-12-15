# Reporte de pruebas y cobertura — ReSEM

**Actualización:** 15 de diciembre de 2026. **Artefactos consultados:** suites JVM/backend, instrumentación y reportes de cobertura regenerados el 15 de diciembre, hora local (Chile).
**Base:** Android `app` + backend `backend`; rama debug y SQLite de archivo en la prueba de concurrencia.

## Resumen vigente al 15/12/2026

- Corrida del 15/12: Android JVM **82/82**, backend **39/39** e instrumentadas en `Pixel_5` (`emulator-5554`) **4/4**, sin fallos, errores ni omisiones.
- El AVD aparece como `emulator-5554 device`; la app debug se instaló y abrió. `BuildConfig.RESERVAS_API_BASE_URL` es `http://10.0.2.2:8080/`; el usuario confirmó login, perfil, foto opcional y las cuentas Encargado/Supervisor.
- Backend Docker reconstruido y `UP`; el volumen `app2_resem-data:/data` sigue montado y los dos logins de rol se verificaron tras recrear el servicio. Seeds desactivados.
- El APK debug pasó `apksigner verify` y se instaló. No hay credenciales de firma release nuevas ni URL HTTPS: release bloqueado.
- `:coverageSummary` terminó correctamente: Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, backend 92,0 %/72,9 % y agregado Android JVM + backend 29,7 %/28,3 % (líneas/ramas). El agregado global no alcanza 80 %.

## Resultado de tests

| Suite | Tests | Aprobados | Fallidos | Omitidos | Evidencia |
|---|---:|---:|---:|---:|---|
| Android JVM (`testDebugUnitTest`) | 82 | 82 | 0 | 0 | XML del 15/12; `app/build/test-results/testDebugUnitTest/` |
| Android instrumentados (Pixel 5 API 30) | 4 | 4 | 0 | 0 | XML del 15/12 en `emulator-5554`; `app/build/outputs/androidTest-results/connected/debug/` |
| Backend Spring Boot | 39 | 39 | 0 | 0 | XML del 15/12; `backend/build/test-results/test/` |
| **Total JVM Android + backend** | **121** | **121** | **0** | **0** | No incluye las cuatro instrumentadas |

Los XML de la corrida del 15/12 registran los mismos totales aprobados: 82 Android JVM, 39 backend y 4 instrumentadas. Las suites cubren ViewModels, repositorios, contratos, roles, perfil, recuperación, invalidación de sesiones, concurrencia y SQLite. El test instrumentado de login puede limpiar la sesión local del emulador; su ejecución fue autorizada y la sesión puede iniciarse de nuevo.

## Incidente previo: ADB `offline` (resuelto en la verificación posterior)

El registro anterior del 14/12 mostró `emulator-5554 offline`, sin borrar datos ni iniciar otro AVD. La comprobación posterior del 14/12 encontró el mismo AVD en estado `device`, instaló/abrió la app y verificó login y perfil; no se repitió `Cold Boot` ni se usó `Wipe Data`.

## Validación visual manual entre roles

En el emulador Pixel 5 API 30 se inició sesión como `ALUMNO` y `ADMIN` usando la app debug conectada al backend local. El alumno envió “Hola prueba de chat”; administración respondió “Respuesta demo al alumno”, y ambos mensajes con sus remitentes se observaron desde la sesión del alumno y la de administración.

Desde la bandeja de administración se aprobó la reserva demo de `Cancha de Fútbol 1` del 15/12/2026, 19:00–20:00. Desapareció de la pestaña `Pendientes`, aumentó el contador `Aprobadas` y, al volver a iniciar sesión como alumno, `Mis Reservas` mostró esa reserva con estado `Aprobada`. **La validación cambió el estado persistido de esa reserva demo**; no se revirtió. También se rechazó desde administración una solicitud de prueba para la misma cancha, 16/12/2026, 18:00–19:00; administración mostró `RECHAZADA`, el alumno la vio como `Rechazada` y la disponibilidad regresó a 12/12 cupos. Esta validación cambió y conserva el registro como rechazado.

No se probó visualmente la cancelación del alumno ni el refresco automático sin cerrar/reabrir la sesión. Los cambios entre roles se confirmaron tras recargar/iniciar sesión; esto no demuestra actualización en tiempo real ni el sondeo mientras la pantalla permanece abierta. Las capturas fueron inspeccionadas durante la sesión, pero no se incorporaron como artefactos permanentes al repositorio.

En confirmaciones manuales posteriores del usuario el 15/12, Clima mostró datos y se recuperó al volver la conexión; funcionaron los temas claro/oscuro/sistema; Calendar abrió el editor desde una reserva aprobada, y los textos revisados de ADMIN/Encargado se vieron correctamente. No se archivaron capturas. El usuario indicó que no era necesario probar Clima sin red; por tanto, ese estado sigue sin validación.

## Docker y persistencia

El contenedor `app2-backend-1` estaba activo y publicaba `127.0.0.1:8080`; `GET /api/v1/health` respondió `UP`. `docker compose config --quiet` pasó y la inspección confirmó el volumen `app2_resem-data` montado en `/data`. En la revisión del 15/12, `docker compose ps` no pudo interpolar la configuración desde la sesión del agente porque allí faltaba `JWT_SECRET`; el estado se confirmó de forma independiente con `docker ps` y health, sin exponer ni cambiar el secreto.

En la actualización posterior, Docker Desktop quedó activo, se reconstruyó/recreó el backend y health volvió a `UP`. El volumen `app2_resem-data:/data` permaneció montado; el usuario comprobó que las cuentas demo Encargado y Supervisor autenticaron después de esa recreación. No se eliminó ni recreó el volumen.

El 15/12 se volvió a comprobar ADB y se ejecutaron con `--rerun-tasks` las suites Android JVM, backend e instrumentadas. `:androidLogicCoverage`, `:backend:jacocoTestReport`, `:app:createDebugAndroidTestCoverageReport` y `:coverageSummary` finalizaron correctamente. La generación de cobertura instrumentada mostró una advertencia de timeout al consultar una propiedad del dispositivo, pero Gradle terminó con código 0 y produjo el informe.

Se reinició el contenedor (sin borrar ni recrear el volumen). El backend volvió a `UP`; la lista de 14 recintos mantuvo la misma huella SHA-256 antes y después, y la consulta autenticada de reservas del alumno recuperó 4 registros (3 `APROBADA`, 1 `RECHAZADA`). La comprobación no creó, canceló ni modificó reservas.

### Incidencias históricas de Docker Desktop antes de su recuperación

En la revalidación del 13/12/2026 se corrigió el Dockerfile para copiar `buildSrc` y el `.dockerignore` para excluir solo directorios de salida conocidos; el patrón genérico anterior también ocultaba el paquete fuente Java `build`. El primer build limpio expuso ese `NO-SOURCE`; tras corregirlo, el siguiente compiló `buildSrc:compileJava` y creó el jar del plugin, pero BuildKit se desconectó con `rpc error ... EOF` antes de finalizar. `docker info` y `docker ps` después no pudieron conectar al pipe de Docker Desktop, así que no se pudo confirmar el estado actual del contenedor ni dar por construida la imagen. Como comprobación independiente, `:backend:bootJar` local pasó en 16 s. No se ordenó reiniciar Docker ni se tocaron volúmenes.

En la revisión posterior se ejecutó `gradlew help --rerun-tasks --no-configuration-cache`: Gradle reconstruyó `buildSrc`, produjo el descriptor y cargó el plugin (`BUILD SUCCESSFUL`). `jar tf buildSrc\build\libs\buildSrc.jar` mostró `CoverageSummaryPlugin.class` y `META-INF/gradle-plugins/com.sebatrejo.resem.coverage-summary.properties`. Este control local no resuelve el build Docker: Docker Desktop sigue sin exponer el pipe del motor en esta sesión y no se modificó el Dockerfile basándose en un fallo no reproducido localmente.

El 14/12/2026 se volvió a ejecutar `docker info --format '{{.ServerVersion}}'`; falló con `failed to connect to the docker API` porque no existe `npipe:////./pipe/dockerDesktopLinuxEngine`. No se reinició Docker ni se tocaron contenedores o volúmenes.

En una revisión anterior de `git diff --check` se informaron avisos sobre `AdminHomeScreen.kt` y conversión LF/CRLF del manifest; ese resultado pertenece a la revisión previa y no sustituye la comprobación final de esta actualización documental.

## Servicio externo Open-Meteo

Una petición real desde el PC, usando coordenadas de Santiago y los parámetros de `WeatherRepository`, respondió correctamente con zona `America/Santiago` y los ocho campos actuales solicitados. Además, el usuario confirmó que Clima mostró datos en Android y volvió a cargar al restablecer la conexión. Esta última comprobación es manual, no tiene captura archivada y no cubre el estado sin red.

## Release y firma — estado vigente: bloqueado

En la comprobación más reciente no se encontraron configuradas las cuatro variables locales de firma (`RESEM_STORE_FILE`, `RESEM_STORE_PASSWORD`, `RESEM_KEY_ALIAS`, `RESEM_KEY_PASSWORD`), y no existe endpoint HTTPS para release. El APK debug sí se verificó con `apksigner` y se instaló; esto no acredita un APK release firmado. La llave comprometida no se reutiliza.

Los párrafos siguientes registran resultados históricos del APK release sin firmar y del keystore anterior; no son instrucciones para reutilizar esa llave.

`:app:assembleRelease` y `:backend:bootJar` finalizaron correctamente. El APK generado es `app/build/outputs/apk/release/app-release-unsigned.apk`, de 10.938.125 bytes, SHA-256 `F37F656ECD91BBE715D43D4BF8682B558A522F156088EC058EDB7C8FA690D1F9`. `aapt dump badging` confirmó el paquete `com.sebatrejo.resem`, versión `1.0`, `minSdk 24` y `targetSdk 37`.

Se añadió a `app/build.gradle.kts` un `signingConfig` que obtiene ruta, alias y contraseñas únicamente de variables de entorno locales (`RESEM_STORE_FILE`, `RESEM_STORE_PASSWORD`, `RESEM_KEY_ALIAS`, `RESEM_KEY_PASSWORD`). El propietario generó un keystore local con alias `resem-release`; no se copió al repositorio ni se registró ninguna contraseña. `:app:assembleDebug` pasó tras el cambio. Sin variables de firma, `:app:validateSigningRelease` falla con `Keystore file not set for signing config release`, evitando producir silenciosamente un release sin firmar.

La firma real, `apksigner verify` y la instalación del APK release siguen pendientes, porque las credenciales deben ingresarse localmente. También falta acordar una configuración de conexión segura para release: el valor base predeterminado es `http://10.0.2.2:8080/`, mientras la autorización de HTTP claro solo está en el manifest `debug`; no se afirma que el release pueda conectarse al backend local. El certificado local contiene `C=SL` como dato identificativo; no impide firmar, aunque no corresponde al código de país de Chile. La EFT DSY1105 2025 menciona entregar el `.jks`; por seguridad, la llave privada no se subirá a GitHub y debe acordarse con el docente una entrega privada/segura.

La llave ubicada en `Documents\resem-release.jks` no debe usarse: su contraseña se compartió en la conversación y debe considerarse comprometida. Hay que crear otra llave con contraseña distinta antes de firmar; el archivo nuevo debe permanecer fuera del repositorio.

## Corridas históricas anteriores a la validación final

El 13/12/2026 se inició otra ejecución de 42 pruebas Android JVM, 19 backend y las instrumentadas. Los XML nuevos de JVM y backend registraron 42/42 y 19/19, con cero fallos, errores u omisiones. La ejecución completa agotó el límite de 20 minutos mientras `:app:connectedDebugAndroidTest` corría y no produjo un XML nuevo de instrumentación. Un segundo intento se detuvo durante `:backend:compileTestJava` por falta de memoria nativa; en ese momento quedaba aproximadamente 1,1 GB de memoria física disponible. Por tanto, esto no cuenta como una nueva ejecución completa de las tres suites; se conserva como evidencia separada de la corrida completa previa (65/65).

El emulador siguió apareciendo como conectado en `adb devices`, pero las llamadas `adb shell` y `adb logcat` no respondieron dentro del límite de espera. No se reinició el emulador ni Docker ni se modificaron datos de la aplicación.

El 14/12 se ejecutaron `:androidLogicCoverage`, `:backend:test --rerun-tasks`, `:app:assembleDebug` y `:backend:bootJar`; 79 tests Android JVM y 33 backend pasaron, y ambos builds finalizaron. Se regeneraron Kover Android JVM y JaCoCo backend. No se repitió instrumentación: `adb devices` mostró el Pixel `offline`; tampoco se generó un `:coverageSummary` nuevo porque depende del reporte instrumentado. Docker config había pasado, pero no se pudo consultar el motor/ejecutar rebuild por la ausencia del pipe de Docker Desktop.

## Cobertura

Los reportes Android JVM e instrumentado, backend y agregado se regeneraron el 15/12. Los porcentajes de `:coverageSummary` se registran con el redondeo que entrega la tarea; no se atribuyen numeradores que no aparecen en su resumen.

| Módulo / tipo | Líneas cubiertas | Ramas cubiertas |
|---|---:|---:|
| Android JVM (módulo completo) | 17,2 % | 20,8 % |
| Android instrumentado | 7,4 % | 4,6 % |
| Backend | 92,0 % | 72,9 % |
| **Agregado ponderado Android JVM + backend** | **29,7 %** | **28,3 %** |
| **Android `ViewModel`/`Repository` (19 clases; `:androidLogicCoverage`)** | **98,44 % (189/192)** | **91,14 % (72/79)** |

El agregado suma Android JVM y backend, cuyos archivos fuente son módulos distintos. **No suma Android instrumentado**: su medición se reporta aparte y sumar ambos alcances Android duplicaría código. El agregado global no alcanza 80 %; `:androidLogicCoverage` selecciona las clases del paquete `ui/viewmodel` y las clases cuyo nombre termina en `Repository`, y mide su cobertura combinada. No incluye pantallas/UI fuera de ese alcance ni se presenta como cobertura global académica.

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
- El chat bidireccional, la aprobación y el rechazo se verificaron visualmente entre ambos roles. El usuario también confirmó Clima con conexión y recuperación, temas, editor Calendar y textos revisados de ADMIN/Encargado; no hay capturas permanentes. Queda pendiente la cancelación visual, el refresco automático con la pantalla abierta y la validación del estado de Clima sin red (no solicitada por el usuario). Los cambios de reserva se confirmaron tras recargar la sesión, no en tiempo real.
- La prueba concurrente usa SQLite de archivo, un pool de una conexión y una sola instancia/JVM; no demuestra coordinación entre varios procesos o contenedores.
- El release está configurado para leer credenciales desde el entorno, pero aún no se generó/verificó/instaló un APK firmado; falta resolver también su endpoint y política de transporte.