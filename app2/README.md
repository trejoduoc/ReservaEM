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

Para ejecutar la aplicación desde Android Studio, mantén la configuración de ejecución `app` seleccionada y elige el AVD compacto deseado en el selector de dispositivo de la barra superior o en Device Manager. No abras `MainActivity` ni una configuración de otra aplicación; el destino se elige en Android Studio y no queda fijado por Gradle.

### Iniciar el backend local con Docker

Abre PowerShell en la raíz `appMovi` y asegúrate de que Docker Desktop esté iniciado. Define una clave JWT aleatoria y habilita las cuentas de demostración; no subas secretos a Git:

```powershell
Set-Location .\ReservaEM\app2
$randomBytes = New-Object byte[] 48
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($randomBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($randomBytes)
$rng.Dispose()
$env:APP_ENV = 'evaluation'
$env:DEMO_USERS_ENABLED = 'true'
$secureDemoPassword = Read-Host 'Define una contraseña temporal para cuentas demo' -AsSecureString
$passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureDemoPassword)
try { $env:DEMO_USERS_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer) }
docker compose up --build -d
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
```

Compose publica el servicio solo en `127.0.0.1:8080` y guarda SQLite en el volumen Docker `resem-data`. Aunque la URL Android predeterminada es `http://10.0.2.2:8080/`, en esta configuración se verificó la conexión del emulador mediante el túnel ADB de abajo, con la app configurada a `http://127.0.0.1:8080/`. Un teléfono físico no puede usar `10.0.2.2` ni este túnel; requeriría configurar acceso de red local de forma controlada. No abras el puerto a Internet. Para probar cuentas demo, define `APP_ENV=evaluation`, `DEMO_USERS_ENABLED=true` y `DEMO_USERS_PASSWORD` de forma local; la contraseña es obligatoria y su límite es 72 bytes UTF-8. Nunca habilites ese seed en producción.

#### Conectar el emulador mediante el túnel ADB (método verificado)

Con Docker y el emulador encendidos, crea el túnel desde PowerShell. Desde la carpeta `app2`, ejecuta:

```powershell
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse tcp:8080 tcp:8080
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse --list
```

Al instalar o recompilar la app para usar ese túnel, apunta su API a `127.0.0.1`:

```powershell
.\gradlew.bat installDebug "-PreservasApiBaseUrl=http://127.0.0.1:8080/"
```

No hace falta repetir la instalación cada vez que abras la app: basta con mantener el backend activo. Vuelve a crear el túnel después de iniciar o reiniciar el emulador. Si ejecutas ▶ Run en Android Studio con la URL predeterminada, vuelve a instalar con el comando anterior para conservar `127.0.0.1`. Si `adb.exe` no está en `C:\AndroidStudio\platform-tools`, usa la ruta `platform-tools\adb.exe` del Android SDK instalado en tu equipo.

Si Android Studio muestra `Error running 'app'`, confirma que `app2` está abierto como proyecto, que la configuración `app` está seleccionada y que el AVD compacto deseado está elegido en el selector de dispositivo. Ejecuta `adb devices -l` desde la terminal de Android Studio: el emulador seleccionado debe aparecer como `device`, no `offline`. Si aparece `offline`, reinicia únicamente ese AVD desde Device Manager con `Cold Boot Now` (no `Wipe Data`), vuelve a crear `adb reverse` y ejecuta ▶ Run; no inicies otro AVD distinto.

El registro desde la app siempre crea cuentas `ALUMNO`; nunca se acepta un rol enviado por el cliente. Las cuentas de demostración se crean al iniciar el backend cuando se habilita el sembrado. También existe el aprovisionamiento opcional de un administrador propio con `ADMIN_BOOTSTRAP_EMAIL` y `ADMIN_BOOTSTRAP_PASSWORD`.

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

`:androidLogicCoverage` regenera el informe JVM y mide directamente clases `ViewModel`/`Repository` sin requerir el emulador. La última corrida host/backend tuvo 79 pruebas Android JVM y 33 backend, sin fallos; el task midió 19 clases, 98,44 % de líneas y 91,14 % de ramas. `:coverageSummary` requiere además el reporte instrumentado y un emulador conectado; la cobertura global del módulo Android/backend es menor y se informa separadamente.

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`. Es un APK de pruebas, no un APK release firmado para publicación.

`PROYECTO_ESTADO.md` resume el estado actual. La ficha técnica vigente para preparar solicitudes de mejora está en [`../../PROYECTO_DETALLE_TECNICO.md`](../../PROYECTO_DETALLE_TECNICO.md). `ficha-tecnica-mejoras.md` conserva detalles históricos de la versión con Firebase y no describe la arquitectura actual.

El diagnóstico académico, el estado de cada requisito y los reportes de pruebas/cobertura están en [`docs/MATRIZ_CUMPLIMIENTO.md`](docs/MATRIZ_CUMPLIMIENTO.md) y [`docs/REPORTE_PRUEBAS.md`](docs/REPORTE_PRUEBAS.md). La arquitectura, contratos REST, guía de demo, preparación de defensa, evidencias y pendientes se documentan en [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md), [`docs/ENDPOINTS_API.md`](docs/ENDPOINTS_API.md), [`docs/GUIA_DEMO.md`](docs/GUIA_DEMO.md), [`docs/GUIA_DEFENSA.md`](docs/GUIA_DEFENSA.md), [`docs/EVIDENCIAS.md`](docs/EVIDENCIAS.md) y [`docs/PENDIENTES.md`](docs/PENDIENTES.md).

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

El endpoint de estado público es `http://127.0.0.1:8080/api/v1/health`. Registro e inicio de sesión son públicos; los recursos funcionales requieren JWT. El login acepta correo electrónico o los nombres de usuario de demostración. La URL base predeterminada de desarrollo es `10.0.2.2`; para la conexión verificada con Compose usa el túnel ADB y la propiedad `-PreservasApiBaseUrl=http://127.0.0.1:8080/`.

HTTP solo se permite para la variante `debug` local; `release` debe configurarse con HTTPS. El Compose incluido se enlaza a loopback y **no debe exponerse a Internet ni usarse con datos reales**. La persistencia local está pensada para una demostración de una sola instancia, no para alta disponibilidad.

## Estado de implementación

| Requisito | Estado comprobado |
| --- | --- |
| Aplicación Kotlin con interfaz y flujos de reserva | Implementada; las pruebas/build deben repetirse en el entorno de entrega. |
| Autenticación | Registro por correo, login por correo/alias, BCrypt y JWT; seed demo opt-in, registro público asigna `ALUMNO`. |
| Roles y permisos | `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`; registro público solo crea `ALUMNO`, encargado modifica recintos asignados y supervisor tiene lectura de reservas. |
| Persistencia | SQLite persistente en un volumen Docker de una instancia; H2 en memoria para pruebas. |
| Reservas y cupos | Android usa la API; el servidor valida estado, horarios, duplicados y cupos en creación/aprobación. |
| Chats | Mensajes persistidos en SQLite y aislados por propietario/administración; disponibles desde `PENDIENTE`/`APROBADA` hasta el fin del bloque, regla controlada por el servidor. |
| API externa | El clima conserva Open-Meteo; la pantalla requiere validación en dispositivo. |
| Perfil y recursos nativos | Lectura/edición del nombre, selector de galería con almacenamiento privado por cuenta, y apertura de Calendar; falta validación visual en el emulador. |
| Recuperación de contraseña | Endpoint de correo con token de un uso y pruebas SMTP simuladas; envío real queda pendiente de configuración SMTP local. |
| Pruebas y compilación Android | 79 Android JVM y 33 backend pasaron; `assembleDebug` y `bootJar` pasaron. Las instrumentadas no se repitieron porque ADB reporta el Pixel `offline`. |
| APK `release` y evidencias | Firma/verificación/instalación `release`, SMTP real, rebuild Docker y validaciones visuales/evidencias siguen pendientes. El 80 % de lógica ViewModel/Repository aún no se acredita. |

## Pruebas

En la última ejecución del 14/12/2026 pasaron 79 pruebas Android JVM y 33 backend (112 en conjunto, sin fallos ni omisiones); `:app:assembleDebug` y `:backend:bootJar` finalizaron correctamente. Las cuatro pruebas instrumentadas corresponden a una ejecución previa y no se repitieron: ADB muestra `emulator-5554 offline`. `:androidLogicCoverage` midió 19 clases `ViewModel`/`Repository`: 98,44 % líneas y 91,14 % ramas; el agregado Android JVM+backend se mantiene por debajo (29,27 %/27,47 %). En sesiones anteriores se verificaron chat, aprobación y rechazo; perfil, galería, recuperación de contraseña, cancelación, clima Android, release firmado y Docker clean build siguen pendientes de validación real.

## Colaboradores

- Sebastian Trejo