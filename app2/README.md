# ReSEM — Gestión de reservas deportivas

Aplicación Android para gestionar solicitudes de uso de recintos deportivos de la Escuela Militar. La autenticación, las reservas, los cupos y los mensajes se administran desde el backend local Spring Boot; el clima continúa usando Open-Meteo.

## Funcionalidades disponibles

- Registro de alumnos por correo e inicio de sesión por correo o alias; el servidor entrega un JWT y asigna uno de cuatro roles (`ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` o `SUPERVISOR`).
- Perfil autenticado: lectura y edición del nombre; foto seleccionada con el picker del sistema, guardada solo en el almacenamiento privado del dispositivo (máx. 5 MB).
- Recuperación de contraseña mediante enlace de correo con token de un solo uso y vigencia de 15 minutos; requiere configurar SMTP localmente y está desactivada por defecto.
- Consulta de recintos y selección de fecha/horario mediante la API propia.
- Navegación inferior del alumno entre Inicio, Reservas y Mensajes; configuración de tema claro, oscuro o según el dispositivo.
- Cálculo de disponibilidad por cupos considerando reservas activas que se superponen en el horario.
- Creación, cancelación, aprobación y rechazo de solicitudes con control de cupos y permisos en el servidor.
- Chats individuales por reserva entre el alumno solicitante y administración desde que queda `PENDIENTE` o `APROBADA` hasta el fin del bloque reservado; no hay que esperar a la semana previa.
- La conversación se bloquea al terminar el bloque o si la solicitud se rechaza. Los mensajes se limpian al consultar conversaciones cuando han pasado ocho días desde el inicio del bloque; la reserva queda como historial.
- Asistente local basado en reglas con accesos rápidos para preguntas frecuentes sobre disponibilidad y reservas; no acepta consultas de texto libre ni utiliza un servicio de IA.
- Preparación de un evento para abrirlo en el calendario del dispositivo; el usuario debe confirmar su creación.
- Sección de clima actual de Santiago con temperatura, sensación térmica, humedad, precipitación y viento desde Open-Meteo.

El backend carga 14 recintos iniciales en SQLite cuando la base está vacía. La base queda persistida en el volumen Docker `resem-data`.

Para una demostración local, se pueden habilitar cuentas de prueba de los cuatro roles:

| Usuario | Rol |
| --- | --- |
| `admin` | `ADMIN` |
| `alumno` | `ALUMNO` |
| `alumno1` | `ALUMNO` |
| `alumno2` | `ALUMNO` |
| `alumno3` | `ALUMNO` |
| `encargado` | `ENCARGADO_RECINTO` |
| `supervisor` | `SUPERVISOR` |

Son cuentas locales de demostración, no deben usarse con datos reales ni en un servicio expuesto. El sembrado está desactivado por defecto y solo se permite cuando `DEMO_USERS_ENABLED=true`, `DEMO_USERS_PASSWORD` está configurada y `APP_ENV` es `development`, `evaluation` o `test`; el entorno predeterminado es `production` y rechaza el seed. La contraseña debe tener 8–72 caracteres y no superar 72 bytes UTF-8 por el límite de BCrypt. En cada arranque habilitado se sincroniza la contraseña de esos alias reservados con el valor local; no se cambian sus roles ni nombres. El registro público sigue creando exclusivamente `ALUMNO`; los roles de personal solo se aprovisionan de forma controlada. No se documentan contraseñas de demostración en este repositorio.

En el volumen local validado también están `encargado-demo@resem.local` (`ENCARGADO_RECINTO`) y `supervisor-demo@resem.local` (`SUPERVISOR`), creados con el seed acotado `scripts/seed-local-role-demo.ps1`; no son los alias `encargado`/`supervisor` de la tabla. El usuario confirmó ambos logins tras reiniciar el backend. El seed está desactivado y la contraseña no se publica; en otro equipo esas cuentas no existen hasta aprovisionarlas explícitamente.

La recuperación de contraseña requiere un servidor SMTP real y se mantiene desactivada si `PASSWORD_RESET_EMAIL_ENABLED` no es `true`. Para habilitarla en la terminal local configura `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` y `PASSWORD_RESET_EMAIL_ENABLED`; no guardes esos valores en Git ni los envíes por chat. Las pruebas usan un remitente simulado y no demuestran entrega a un buzón real.

## Tecnologías y arquitectura actual

- Kotlin, Jetpack Compose y Material 3.
- Navigation Compose para los flujos de alumno, administración, encargado y supervisor.
- Organización Android con pantallas, modelos, lógica de reservas y `AuthViewModel`.
- Retrofit, OkHttp y Gson para el backend local y Open-Meteo.
- Spring Boot con JWT, contraseñas BCrypt, autorización por rol y SQLite persistente.
- Docker Compose para ejecutar el servicio y conservar la base de datos en un volumen.
- Pruebas JVM con JUnit para ViewModels, repositorios, contratos REST, lógica de reservas, mapeo de estados, clima y eventos.

La app guarda el JWT y los datos básicos de sesión en preferencias cifradas Android. SQLite en el backend es la única fuente de verdad para cuentas, reservas, estados, cupos, recintos y chats. No se copian automáticamente datos históricos de Firebase; las cuentas se deben registrar nuevamente y los datos remotos antiguos requieren una exportación autorizada si se necesitan conservar.

## Guía de desarrollo y ejecución

### Obtener y abrir el proyecto

El repositorio guarda esta aplicación dentro de la carpeta `app2`. Clona el repositorio y abre esa carpeta (no la carpeta contenedora) en Android Studio:

```powershell
git clone https://github.com/trejoduoc/ReservaEM.git
```

Se requiere Android Studio con el SDK solicitado por el proyecto y conexión a internet para descargar las dependencias de Gradle. También se puede abrir directamente `app2` si ya se tiene el repositorio clonado.

Para ejecutar la aplicación desde Android Studio, mantén la configuración de ejecución `app` seleccionada y elige el AVD existente `Pixel_5` en el selector de dispositivo de la barra superior o Device Manager. En esta validación ADB lo identificó como `emulator-5554 device`. No abras `MainActivity` ni una configuración de otra aplicación, no inicies otro AVD y no uses `Wipe Data`.

### Iniciar el backend local con Docker

Abre PowerShell en la raíz del repositorio `ReservaEM` y asegúrate de que Docker Desktop esté iniciado. Define una clave JWT local; el ejemplo deja los seeds desactivados por defecto y no subas secretos a Git:

```powershell
Set-Location .\app2
$randomBytes = New-Object byte[] 48
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($randomBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($randomBytes)
$rng.Dispose()
docker compose up --build -d backend
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
```

Compose publica el servicio solo en `127.0.0.1:8080` y guarda SQLite en el volumen Docker `resem-data`. El AVD `Pixel_5` de Android Studio quedó verificado con la URL debug predeterminada `http://10.0.2.2:8080/`; no se necesitó `adb reverse`. Un teléfono físico no puede usar `10.0.2.2`; no abras el puerto a Internet. Los seeds están deshabilitados por defecto. La tabla anterior describe el seed general de siete alias; para el par local encargado/supervisor usado en esta validación, consulta `scripts/seed-local-role-demo.ps1`. Las contraseñas no se incluyen en el repositorio.

#### Ruta alternativa: túnel ADB reverse

Con Docker y el emulador encendidos, crea el túnel desde PowerShell. Desde la carpeta `app2`, ejecuta:

```powershell
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse tcp:8080 tcp:8080
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse --list
```

El flujo actual validado utiliza `10.0.2.2`. Solo si esa ruta falla en otro entorno, y tras verificar backend/health, se puede instalar con la ruta alternativa `127.0.0.1`:

```powershell
.\gradlew.bat installDebug "-PreservasApiBaseUrl=http://127.0.0.1:8080/"
```

Comprueba `BuildConfig.RESERVAS_API_BASE_URL` después de compilar. Si ejecutas ▶ Run con la configuración predeterminada, Android Studio puede reinstalar `10.0.2.2`; no supongas que conserva la URL de un túnel anterior. Si `adb.exe` no está en `C:\AndroidStudio\platform-tools`, usa la ruta `platform-tools\adb.exe` del SDK instalado en tu equipo.

Si Android Studio muestra `Error running 'app'`, confirma que `app2` está abierto, la configuración `app` seleccionada y el AVD original elegido. Ejecuta `adb devices -l`: debe aparecer `device`, no `offline`. Si aparece `offline`, usa `Cold Boot Now` únicamente para ese AVD desde Device Manager (nunca `Wipe Data`), espera a que vuelva a `device` y ejecuta ▶ Run; no inicies otro AVD.

El registro desde la app siempre crea cuentas `ALUMNO`; nunca se acepta un rol enviado por el cliente. El seed completo puede crear siete alias demo; `scripts/seed-local-role-demo.ps1` crea/verifica solo el par local encargado/supervisor. El seed quedó desactivado. También existe el aprovisionamiento opcional de un administrador propio con `ADMIN_BOOTSTRAP_EMAIL` y `ADMIN_BOOTSTRAP_PASSWORD`.

### Ejecutar pruebas y compilar

En Windows, abre una terminal en la carpeta `app2` y ejecuta:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat :backend:test
.\gradlew.bat assembleDebug
.\gradlew.bat :app:createDebugUnitTestCoverageReport
.\gradlew.bat :androidLogicCoverage
.\gradlew.bat :backend:jacocoTestReport
```

`:androidLogicCoverage` regenera el informe JVM y mide directamente clases `ViewModel`/`Repository` sin requerir el emulador. La corrida del 15/12/2026 registró 82/82 pruebas Android JVM, 39/39 backend y 4/4 instrumentadas en el AVD `emulator-5554`, sin fallos. El alcance de 19 clases `ViewModel`/`Repository` obtuvo 98,44 % de líneas y 91,14 % de ramas. `:coverageSummary` requiere además los informes instrumentados; las métricas globales actuales son Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, backend 92,0 %/72,9 % y agregado Android JVM+backend 29,7 %/28,3 % (líneas/ramas). El agregado global permanece bajo 80 %.

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`. Es un APK de pruebas, no un APK release firmado para publicación.

`PROYECTO_ESTADO.md` resume el estado actual. La ficha final de entrega está en [`docs/FICHA_TECNICA_FINAL.md`](docs/FICHA_TECNICA_FINAL.md). `ficha-tecnica-mejoras.md` conserva detalles históricos de Firebase/Firestore; el índice del archivo histórico está en [`docs/historico/README.md`](docs/historico/README.md).

El estado y la cobertura están en [`docs/MATRIZ_CUMPLIMIENTO.md`](docs/MATRIZ_CUMPLIMIENTO.md) y [`docs/REPORTE_PRUEBAS.md`](docs/REPORTE_PRUEBAS.md). La arquitectura, contrato REST canónico, guías, permisos, evidencias, changelog e índice histórico están en [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md), [`docs/API_ENDPOINTS.md`](docs/API_ENDPOINTS.md), [`docs/GUIA_EJECUCION.md`](docs/GUIA_EJECUCION.md), [`docs/GUIA_EMULADOR.md`](docs/GUIA_EMULADOR.md), [`docs/MATRIZ_PERMISOS.md`](docs/MATRIZ_PERMISOS.md), [`docs/GUIA_DEFENSA.md`](docs/GUIA_DEFENSA.md), [`docs/EVIDENCIAS.md`](docs/EVIDENCIAS.md), [`docs/CHANGELOG_FINAL.md`](docs/CHANGELOG_FINAL.md), [`docs/historico/README.md`](docs/historico/README.md) y [`docs/PENDIENTES.md`](docs/PENDIENTES.md).

## Persistencia y datos

El backend Spring Boot es la única fuente de verdad para cuentas, recintos, reservas y mensajes. SQLite se persiste en el volumen Docker `resem-data`; los estados `PENDIENTE` y `APROBADA` ocupan cupos y las validaciones de creación/aprobación se realizan en el servidor. La disponibilidad no expone nombres ni correos de otros alumnos.

Android guarda el token y la información mínima de sesión en `EncryptedSharedPreferences`. Los mensajes se consultan desde la API y se eliminan al expirar el plazo de chat cuando se consulta la lista de conversaciones. El clima sigue usando `https://api.open-meteo.com/` de forma independiente.

La configuración anterior de Firebase no se conecta ni se migra automáticamente. Para conservar datos históricos remotos se necesita una exportación autorizada y una migración controlada; las cuentas anteriores no se copian. El código vigente no depende de Firebase Authentication ni Firestore.

## Prueba manual del backend REST

El módulo `backend` ejecuta la API con SQLite en Docker; H2 se reserva para las pruebas automatizadas. Para probarla en Windows, usa el comando Compose anterior. También puedes iniciar el backend fuera de Docker, desde `app2`, definiendo `JWT_SECRET` y ejecutando:

```powershell
.\gradlew.bat :backend:test
.\gradlew.bat :backend:bootRun
```

El endpoint de estado público es `http://127.0.0.1:8080/api/v1/health`. Registro e inicio de sesión son públicos; los recursos funcionales requieren JWT. El login acepta correo electrónico o alias de demostración. La URL base debug predeterminada `http://10.0.2.2:8080/` se verificó desde el AVD actual; el túnel `adb reverse` con `-PreservasApiBaseUrl=http://127.0.0.1:8080/` queda como alternativa, no como la instalación actual.

HTTP solo se permite para la variante `debug` local; `release` debe configurarse con HTTPS. El Compose incluido se enlaza a loopback y **no debe exponerse a Internet ni usarse con datos reales**. La persistencia local está pensada para una demostración de una sola instancia, no para alta disponibilidad.

## Estado de implementación

| Requisito | Estado comprobado |
| --- | --- |
| Aplicación Kotlin con interfaz y flujos de reserva | Implementada; suites JVM e instrumentadas aprobadas el 15/12 y APK debug instalado en el AVD. |
| Autenticación | Registro por correo, login por correo/alias, BCrypt y JWT; seed demo opt-in, registro público asigna `ALUMNO`. |
| Roles y permisos | `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`; registro público solo crea `ALUMNO`, encargado modifica recintos asignados y supervisor tiene lectura de reservas. |
| Persistencia | SQLite persistente en un volumen Docker de una instancia; H2 en memoria para pruebas. |
| Reservas y cupos | Android usa la API; el servidor valida estado, horarios, duplicados y cupos en creación/aprobación. |
| Chats | Mensajes persistidos en SQLite y aislados por propietario/administración; disponibles desde `PENDIENTE`/`APROBADA` hasta el fin del bloque, regla controlada por el servidor. |
| API externa | Clima con Open-Meteo confirmado por el usuario en Android; cargó datos y recuperó tras restablecer la conexión. Sin prueba sin red ni captura archivada. |
| Perfil y recursos nativos | Perfil/foto opcional y apertura del editor Calendar desde una reserva aprobada confirmados por el usuario; no hay captura archivada y abrir el editor no demuestra que el evento se guardara/sincronizara. |
| Recuperación de contraseña | Endpoint de correo con token de un uso y pruebas SMTP simuladas; envío real queda pendiente de configuración SMTP local. |
| Integración Android–API | Verificada en `Pixel_5` (`emulator-5554 device`) con `http://10.0.2.2:8080/`; el usuario confirmó login, perfil e imagen opcional. |
| Pruebas y compilación Android | Corrida 15/12: 82 Android JVM, 39 backend y 4 instrumentadas aprobadas; `assembleDebug` completado previamente. |
| APK debug/release | APK debug verificado con `apksigner` e instalado. Release bloqueado por ausencia de llave nueva y endpoint HTTPS. |

## Pruebas

La corrida y los informes regenerados el 15/12/2026 registran 82/82 pruebas Android JVM, 39/39 backend y 4/4 instrumentadas en `emulator-5554`, sin fallos ni omisiones. `:app:assembleDebug` había finalizado y el APK debug fue verificado con `apksigner` e instalado en el mismo AVD. El backend Docker respondió `UP` y el volumen `app2_resem-data:/data` siguió montado; la consulta `docker compose ps` desde la sesión del agente no estuvo disponible porque faltaba `JWT_SECRET` en esa sesión, pero el contenedor se confirmó con `docker ps` y health. El usuario confirmó login/perfil, cuentas demo de Encargado/Supervisor, funcionamiento de los tres temas, carga y recuperación de Clima, apertura del editor Calendar y visualización correcta de textos en ADMIN/Encargado; estas confirmaciones no tienen capturas archivadas. La cobertura fue: `:androidLogicCoverage` en 19 clases `ViewModel`/`Repository`, 98,44 % líneas/91,14 % ramas; Android JVM completo 17,2 %/20,8 %; instrumentadas 7,4 %/4,6 %; backend 92,0 %/72,9 %; agregado Android JVM+backend 29,7 %/28,3 %. El agregado global queda bajo 80 %. El APK release sigue bloqueado por HTTPS y keystore nuevo; SMTP real, cancelación visual, sondeo con pantalla abierta y capturas permanentes siguen pendientes.

## Colaboradores

- Sebastian Trejo