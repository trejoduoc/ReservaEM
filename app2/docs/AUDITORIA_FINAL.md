# Auditoría técnica inicial — ReSEM

**Fecha:** 14 de diciembre de 2026
**Alcance:** inspección estática y comprobaciones de Git, Docker, ADB y HTTP desde el AVD. Antes del rebuild, Logcat confirmó `401` en `/api/v1/auth/me`; después del rebuild el usuario confirma que login, perfil y selección de imagen funcionan. No hay un `401` posterior en la traza Android ni rechazo reciente en logs backend. Se ejecutaron pruebas dirigidas y `assembleDebug`; el agente no usó ni solicitó credenciales reales. El síntoma está resuelto, pero no se identificó qué hizo que la imagen anterior rechazara el token.

## Actualización de cierre — 15 de diciembre de 2026

- **Conectividad P0:** el Docker Desktop ya está activo; el backend reconstruido responde `UP`. El AVD existente `Pixel_5` (`emulator-5554`) está en estado `device`. La app instalada usa `http://10.0.2.2:8080/`; login y `/api/v1/auth/me` funcionan según confirmación del usuario. La causa del `401` inicial sigue sin aislarse; no se retiró la expiración de sesión.
- **Perfil y pantallas:** el usuario confirmó perfil alumno y selección de imagen. La foto es opcional, privada/local y no se envía al backend. El usuario también confirmó que los títulos/textos revisados en Encargado y ADMIN ya se ven correctamente.
- **Demo local:** `encargado-demo@resem.local` (`ENCARGADO_RECINTO`) y `supervisor-demo@resem.local` (`SUPERVISOR`) se verificaron tras recrear el servicio. El seed quedó desactivado; la contraseña no se transcribe. Docker conserva `app2_resem-data:/data`.
- **Automatización:** corrida del 15/12: 82/82 Android JVM, 39/39 backend y 4/4 instrumentadas, sin fallos, errores ni omisiones; APK debug firmado con la clave debug verificada por `apksigner`, instalado y abierto en el AVD.
- **Cobertura:** 19 clases `ViewModel`/`Repository` (98,44 % líneas, 91,14 % ramas); `:coverageSummary`: Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, backend 92,0 %/72,9 %, agregado Android JVM+backend 29,7 %/28,3 %. El total agregado no alcanza 80 %.
- **Bloqueos de entrega:** APK release, HTTPS y SMTP real siguen pendientes externos. Las variables locales de firma no están configuradas; la llave comprometida no se reutiliza. No se inició un emulador distinto ni se borró el AVD/volumen.

El detalle siguiente conserva la auditoría inicial del 14/12; donde sus estados difieran, prevalece esta actualización y [`MATRIZ_CUMPLIMIENTO.md`](MATRIZ_CUMPLIMIENTO.md).

## Resumen ejecutivo

La arquitectura vigente observada coincide en lo esencial con Android nativo en Kotlin/Jetpack Compose, una API REST Spring Boot y SQLite persistente en Docker. El bloqueo inicial era que Docker Desktop estaba cerrado; tras abrirlo, el backend quedó `Up` y el AVD alcanzó health por `10.0.2.2`. Antes del rebuild, el `401` de `/api/v1/auth/me` explicaba el cierre; después de reconstruir el backend, el usuario reporta que login y perfil funcionan y no aparecen rechazos nuevos. La foto es opcional/local. La causa del comportamiento anterior sigue sin confirmación.

El usuario informó que el AVD integrado funciona. ADB está disponible en `C:\AndroidStudio\platform-tools\adb.exe`; `emulator-5554` está en estado `device` y `adb emu avd name` identificó `Pixel_5`. Se verificó el arranque de `MainActivity` en ese dispositivo. Login y perfil funcionales después del rebuild son confirmación del usuario; la ausencia de eventos `ReSemAuth` posteriores al rebuild es la comprobación técnica complementaria.

## Estado del repositorio y límites aplicados

- `ReservaEM` está en `main`, commit `4dc21ec`, sincronizado con `origin/main`.
- Al iniciar la auditoría, el árbol tenía nueve entradas locales: cuatro eliminaciones de archivos, cuatro modificaciones bajo `app2/.idea` y el archivo sin seguimiento `app2/.idea/deviceManager.xml`. Se preservaron intactas; no se hizo limpieza ni reset.
- No se encontró `app2/local.properties`. La ubicación de `adb.exe` se identificó por comprobación de rutas conocidas; no se consultó ni modificó la selección de dispositivos en el IDE.
- En el diagnóstico inicial se mantuvieron sin cambios la URL de API, el binding de Docker y los datos/volúmenes. Más adelante se reconstruyó el backend y se aprovisionaron/restablecieron solo las dos cuentas demo autorizadas, manteniendo el volumen persistente y el seed apagado.

## Hallazgos por prioridad

### P0 — Bloqueos de ejecución, conectividad y secretos

| Hallazgo | Evidencia y estado | Siguiente comprobación |
|---|---|---|
| Conectividad y sesión de perfil | `GET /api/v1/health` devolvió `200`/`UP` desde `emulator-5554` a `10.0.2.2:8080`; el BuildConfig instalado contiene `http://10.0.2.2:8080/`. Antes del rebuild, Logcat registró `HTTP 401 from /api/v1/auth/me; expiring local session.` Tras reconstruir el backend, el usuario confirmó que puede entrar al perfil y la traza no registra otro `401`. | Síntoma resuelto y flujo funcional reportado; causa histórica sin aislar. Vigilar si reaparece antes de aplicar cambios a la lógica de expiración. |
| Docker y volumen persistente | Inicialmente Docker Desktop estaba cerrado. El usuario lo abrió; después se reconstruyó y recreó `app2-backend-1`. El contenedor quedó `Up`, el health devuelve `UP` y sus mounts siguen mostrando `app2_resem-data:/data`. Los logins de las dos cuentas demo continuaron funcionando tras la recreación; el reporte registra además la comprobación de catálogo y reservas antes/después del reinicio. No se eliminó el volumen. | La persistencia local está comprobada para esta instancia/volumen; no demuestra backup ni operación multiinstancia. No ejecutar `down -v` ni eliminar el volumen. |
| AVD y paquete debug | `adb devices -l` reporta `emulator-5554 device`; el nombre consultado es `Pixel_5`. `adb reverse --list` no muestra forwards; la ruta predeterminada `10.0.2.2` sí respondió. `assembleDebug` terminó con éxito y el APK se instaló en el mismo AVD. No se inició ni creó otro emulador. | La nueva sesión funciona según reporte del usuario. Mantener el backend activo mientras se prueba en Android Studio. |
| Contrato y revisión del perfil | Android y Spring coinciden en `POST /api/v1/auth/login` y `GET /api/v1/auth/me`. `AuthFlowTest` valida login→`/me` en SQLite en memoria y el rechazo de token inválido; `AuthRepositoryTest` valida el bearer enviado; las pruebas pasan con datos sintéticos. `ProfileScreen` llama a `refreshProfile` al entrar. La foto se guarda en el dispositivo y no es requerida ni enviada al servidor. | El perfil funciona después del rebuild según el usuario. Si el `401` reaparece, conservar la expiración y revisar la causa sanitizada del backend. |
| La llave de firma anterior está comprometida según los reportes existentes | `MATRIZ_CUMPLIMIENTO.md`, `REPORTE_PRUEBAS.md` y `PENDIENTES.md` advierten que no se reutilice el keystore cuya contraseña quedó expuesta. El APK release firmado y su endpoint HTTPS no están acreditados. | Mantener el release bloqueado hasta que el propietario cree/configure una llave nueva fuera del repositorio y exista un endpoint HTTPS válido. No solicitar ni incluir secretos en Git o documentación. |

### P1 — Autorización, reservas y persistencia

- `SecurityConfig` declara sesiones stateless, BCrypt y autenticación requerida para rutas privadas; `RoleAuthorizationTest` contiene casos de acceso de encargado asignado/no asignado, supervisor de solo lectura y denegaciones. Esta inspección no vuelve a ejecutar las pruebas ni acredita por sí sola el comportamiento actual del servicio.
- `SQLiteConcurrentReservationsTest` sincroniza dos solicitudes concurrentes por el último cupo usando SQLite de archivo, pool de una conexión y una sola JVM. Es evidencia de ese alcance, no de coordinación entre varios procesos o instancias.
- En esta actualización pasaron `RoleAuthorizationTest`, `ReservaControllerTest` y `SQLiteConcurrentReservationsTest`; roles/reservas usan H2 aislado y la prueba de concurrencia usa SQLite de archivo. El alcance es el de las suites ejecutadas, no multiinstancia.
- El seed general procesa siete alias y restablece sus claves al habilitarse; para esta demostración local se usó el script acotado solo a `ENCARGADO_RECINTO` y `SUPERVISOR`. Las cuentas `encargado-demo@resem.local` y `supervisor-demo@resem.local` se crearon/verificaron con la clave introducida en prompt oculto; luego se confirmó el login tras reconstruir el backend y el seed quedó desactivado. No se documenta la contraseña.
- La API y SQLite son la fuente de verdad de negocio. El volumen `app2_resem-data:/data` se mantuvo tras recrear el servicio; health volvió a `UP` y el usuario confirmó que las dos cuentas demo autenticaron después, evidencia de persistencia de esas cuentas (no backup ni multiinstancia).
- Los XML generados en la corrida del 15/12 registran 82/82 Android JVM, 39/39 backend y 4/4 instrumentadas. La cobertura se desglosa en `REPORTE_PRUEBAS.md`.

### P2 — Validación visual y funcionalidades complementarias

- El usuario confirmó perfil y picker de foto, acceso a Encargado/Supervisor, textos revisados en ADMIN/Encargado, Clima con datos y recuperación tras reconexión, temas claro/oscuro/sistema y apertura del editor Calendar.
- No se archivaron capturas; el usuario indicó que no era necesario probar Clima sin red. Siguen pendientes los recorridos visuales completos de los cuatro roles, cancelación, refresco con pantalla abierta y recuperación con SMTP real; los tests JVM no reemplazan esas verificaciones.

### P3 — Coherencia y cierre documental

- La fotografía inicial de ADB `offline` quedó reemplazada por la verificación `emulator-5554 device`; estados antiguos se conservan explícitamente como historial y los resúmenes vigentes están al inicio de matriz, pendientes y reporte.
- El árbol tenía nueve entradas locales al inicio de esta fase documental; se conservaron. La auditoría inicial no publicó cambios; después, por solicitud del usuario, las mejoras del proyecto se publicaron selectivamente en `main` (`713ba4c`, merge `1a04cde`), excluyendo `.idea` personal y la eliminación local de `informacion proyecto.txt`. Al inicio de la auditoría, `main` estaba sincronizada con `origin/main`.
- Los contratos fueron consolidados en `docs/API_ENDPOINTS.md`; `ENDPOINTS_API.md` ahora es solo un enlace de compatibilidad. Se crearon ficha final, guías, matriz de permisos, changelog e índice histórico; los enlaces vigentes se actualizaron.
- La arquitectura documentada reconoce MVVM parcial. El catálogo Gradle conserva un alias/versionado de Firebase Auth que no aparece en las dependencias del módulo `app`; no se usa como arquitectura vigente y no se eliminó durante esta auditoría.

## Configuración inspeccionada

- Android declara `applicationId`/namespace `com.sebatrejo.resem`, `minSdk 24`, `compileSdk` y `targetSdk 37`; el manifest principal declara permiso `INTERNET` y el manifest `debug` habilita HTTP claro local.
- Las versiones declaradas son Kotlin `2.2.10`, Android Gradle Plugin `9.5.3`, Gradle wrapper `9.6.0`, backend Java `17` y Spring Boot `3.5.16`. `assembleDebug` finalizó correctamente; esto verifica que el módulo Android compila en este entorno, no las suites backend/instrumentadas ni la compatibilidad de todos los flujos.
- `application.properties` define puerto `8080`, SQLite, pool máximo de una conexión, secreto JWT externo, ambos seeds demo desactivados por defecto y correo de recuperación desactivado por defecto. El contenedor activo confirma `DEMO_USERS_ENABLED=false`.
- Los contratos revisados coinciden en `POST /api/v1/auth/login`; el sondeo sintético inválido recibió `401` esperado. Después del rebuild, el usuario reporta autenticación y perfil correctos en la app.

## Resultado de esta fase

- **Verificado:** la corrida del 15/12 reporta 82 Android JVM, 39 backend y 4 instrumentadas aprobadas; APK debug verificado con `apksigner` e instalado en AVD. Docker/backend está `UP`, el volumen existe, las dos cuentas autorizadas autenticaron y el AVD integrado permanece como único dispositivo probado.
- **Confirmación manual:** login/perfil alumno, foto opcional, login Encargado/Supervisor, textos revisados en ADMIN/Encargado, clima con datos y recuperación tras reconexión, temas y apertura del editor Calendar.
- **Pendiente externo:** release firmado con una llave nueva, endpoint HTTPS y SMTP real; faltan capturas permanentes, recorridos visuales completos, cancelación/refresco y clima sin red (no solicitado). El agregado de cobertura Android/backend sigue bajo 80 % aunque el scope ViewModel/Repository supera 80 %.
- **Límites aplicados:** no se inició otro AVD, no se cambió la URL debug, no se ejecutó `Wipe Data`, no se borró volumen ni se publicaron secretos. Las mejoras autorizadas se publicaron selectivamente; se conservan sin publicar las preferencias de `.idea` y la eliminación local de `informacion proyecto.txt`.