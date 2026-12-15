# Backend de ReSEM

API Spring Boot que gestiona autenticación, recintos, reservas, disponibilidad de cupos y mensajes. La autenticación es propia (BCrypt + JWT) y SQLite es la única fuente de verdad.

## Arranque local con Docker Compose

Abre PowerShell en la raíz `appMovi` y asegúrate de que Docker Desktop esté iniciado. Define una clave JWT aleatoria, habilita el seed de demostración y levanta el servicio:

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

Compose publica el API solo en `127.0.0.1:8080`, usa `jdbc:sqlite:/data/resem.db` y persiste `/data` en el volumen `resem-data`. `JWT_SECRET` es obligatorio y debe tener al menos 32 bytes. El entorno predeterminado es `APP_ENV=production`; el backend rechaza el seed si `DEMO_USERS_ENABLED=true` en ese entorno. Para la demo local, establece `APP_ENV=evaluation`, `DEMO_USERS_ENABLED=true` y `DEMO_USERS_PASSWORD` en la terminal; la contraseña se solicita de forma oculta, debe tener 8–72 caracteres y no superar 72 bytes UTF-8. Se crean los usuarios reservados `admin`, `alumno`, `alumno1`, `alumno2` y `alumno3` si faltan; en cada arranque habilitado se sincroniza su contraseña local sin cambiar rol ni nombre. El login convierte estos alias en correos internos `@resem.local`. Como alternativa se puede aprovisionar un administrador propio con `ADMIN_BOOTSTRAP_EMAIL` y `ADMIN_BOOTSTRAP_PASSWORD`. No se incluyen contraseñas de demostración en la documentación versionada.

Con `DEMO_USERS_ENABLED=true`, el seed también crea `encargado` (`ENCARGADO_RECINTO`) y `supervisor` (`SUPERVISOR`) con la contraseña local configurada. El backend rechaza el seed en producción; el registro público sigue asignando únicamente `ALUMNO`.

El chequeo público es `GET http://127.0.0.1:8080/api/v1/health`. El resto de los recursos requieren `Authorization: Bearer <JWT>`, excepto los dos endpoints públicos de recuperación descritos abajo.

## Endpoints principales

| Método | Ruta | Acceso |
| --- | --- | --- |
| `POST` | `/api/v1/auth/register` | Público; solo crea rol `ALUMNO`. |
| `POST` | `/api/v1/auth/login` | Público; acepta correo o alias de demostración y devuelve JWT y usuario. |
| `GET`, `PUT` | `/api/v1/auth/me` | JWT; consulta/modifica solo el nombre del usuario autenticado; no cambia correo ni rol. |
| `POST` | `/api/v1/auth/forgot-password` | Público; respuesta genérica `202`; envía enlace solo si SMTP está habilitado/configurado. |
| `POST` | `/api/v1/auth/reset-password` | Público; consume token de un uso, cambia la clave e invalida sesiones previas. Vigencia predeterminada: 15 minutos. |
| `GET` | `/api/v1/health` | Público. |
| `GET` | `/api/v1/recintos` | JWT; encargado solo recibe recintos asignados. |
| `GET` | `/api/v1/recintos/{id}/disponibilidad?fecha=...` | JWT; encargado solo consulta recintos asignados. |
| `GET` | `/api/v1/recintos/encargados` | Solo `ADMIN`; lista usuarios con rol encargado. |
| `PUT` | `/api/v1/recintos/{id}/encargado` | Solo `ADMIN`; asigna un usuario `ENCARGADO_RECINTO`. |
| `PUT` | `/api/v1/recintos/{id}/estado` | `ADMIN` o encargado asignado a ese recinto. |
| `GET` | `/api/v1/reservas` | JWT; `ALUMNO`: propias; `ADMIN`/`SUPERVISOR`: todas. |
| `POST` | `/api/v1/reservas` | Solo `ALUMNO`; crea solicitud pendiente. |
| `GET` | `/api/v1/reservas/{id}` | Propietario, `ADMIN` o `SUPERVISOR`. |
| `DELETE` | `/api/v1/reservas/{id}` | Propietario o `ADMIN`. |
| `PUT` | `/api/v1/reservas/{id}/estado` | Solo `ADMIN`; resuelve solicitudes pendientes. |
| `GET` | `/api/v1/mensajes/conversaciones` | Usuario autenticado; lista según rol/propiedad. |
| `GET`, `POST` | `/api/v1/reservas/{id}/mensajes` | Propietario o `ADMIN`; reserva `PENDIENTE`/`APROBADA` y bloque aún no terminado. |

Las reservas pendientes y aprobadas consumen capacidad por cada bloque de 30 minutos; las solicitudes rechazadas no. El servidor comprueba horario futuro, cupos, duplicados por usuario, propiedad de recursos y rol, sin confiar en IDs o nombres enviados por el cliente.

El chat se puede abrir desde que se crea la solicitud y permanece disponible durante cualquier tiempo de espera, siempre que siga `PENDIENTE` o pase a `APROBADA`. No se limita a los siete días previos: se cierra al terminar el bloque reservado o si se rechaza la solicitud. Los mensajes se eliminan al consultar conversaciones cuando pasan ocho días desde el comienzo del bloque; la reserva se conserva como historial.

Los cuatro roles son `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`. El supervisor es de solo lectura y no puede crear, aprobar, eliminar ni cambiar recintos. Los roles del personal se aprovisionan mediante seed de evaluación o intervención controlada; el registro público nunca los asigna.

## Recuperación de contraseña por correo

La función está desactivada por defecto (`PASSWORD_RESET_EMAIL_ENABLED=false`). Para habilitarla en un entorno privado, configura `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` y `PASSWORD_RESET_EMAIL_ENABLED=true`; no guardes ni publiques esas credenciales. SMTP real no se valida con las pruebas, que simulan el remitente. El backend guarda únicamente el hash SHA-256 del token aleatorio, limita la vigencia a 15 minutos por defecto, responde de forma genérica para evitar enumerar cuentas y elimina el token si falla la entrega. El deep link predeterminado es `resem://password-reset`.

## Pruebas y ejecución sin Docker

Desde `app2`, ejecuta `:backend:test` con Gradle (usa H2 en memoria para las pruebas). Para iniciar `:backend:bootRun` fuera de Compose define `JWT_SECRET` y configura `SPRING_DATASOURCE_URL`, el driver y el dialecto SQLite si necesitas una ruta persistente específica.

La URL predeterminada de la app para el emulador es `http://10.0.2.2:8080/`; se verificó login y perfil en el AVD Android Studio `Pixel_5` (`emulator-5554 device`) con esa URL. `adb reverse` y `-PreservasApiBaseUrl=http://127.0.0.1:8080/` son una ruta alternativa, no la configuración instalada actual; consulta `../docs/GUIA_EMULADOR.md`. En `release` se requiere un endpoint HTTPS real y el Gradle property `-PreservasApiBaseUrl=https://<host>/`; actualmente no existe ese endpoint y el release permanece bloqueado.

## Alcance y limitaciones

- SQLite y el bloqueo de cupos están pensados para una instancia de demostración local, no para escalar a múltiples réplicas o Internet.
- El volumen Docker sobrevive a reinicios de contenedor; no existe copia automática de seguridad.
- No se importan automáticamente usuarios, hashes de contraseñas ni datos antiguos de Firebase/Firestore. Para conservarlos se necesita una exportación autorizada y un proceso de migración separado.
- `H2` se utiliza únicamente en las pruebas; el contenedor usa SQLite.