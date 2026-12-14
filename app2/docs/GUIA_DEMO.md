# Guía reproducible de demostración local

## Requisitos

- Windows PowerShell, Docker Desktop iniciado y Android Studio/SDK instalados.
- Emulador Android en ejecución y proyecto `ReservaEM/app2` abierto.
- Conexión a Internet para descargar dependencias en un build frío y consultar Open-Meteo.
- Para demostrar recuperación de contraseña: SMTP de evaluación configurado en variables de entorno locales; sin ese servicio, el endpoint es genérico y no entrega correo.
- No ejecutar con datos reales ni publicar el backend. Compose enlaza el puerto únicamente a `127.0.0.1`.

## 1. Iniciar backend

Desde PowerShell, en la carpeta `ReservaEM\app2`, genera una clave efímera en memoria para esta terminal y habilita el seed de evaluación:

```powershell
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
docker compose config --quiet
docker compose up --build -d
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
```

La API debe responder `status: UP`. La contraseña de las cuentas seed se solicita sin mostrar caracteres, debe tener 8–72 caracteres y no superar 72 bytes UTF-8; queda solo en el entorno de esta terminal y el backend la exige únicamente si el seed está habilitado. Si el build falla, no borres volúmenes: conserva el texto final y revisa `docker compose logs --tail 80`. El volumen `resem-data` contiene SQLite; no uses `docker compose down -v`.

## 2. Conectar Pixel/emulador

Con el backend y emulador activos, en PowerShell aplica el túnel ADB. Sustituye la ruta si Android SDK está instalado en otro lugar:

```powershell
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse tcp:8080 tcp:8080
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse --list
```

Desde `ReservaEM\app2`, instala debug con la base del túnel:

```powershell
.\gradlew.bat installDebug "-PreservasApiBaseUrl=http://127.0.0.1:8080/"
```

Al reiniciar el emulador, vuelve a crear `adb reverse`. Si en Android Studio usas ▶ Run con la URL predeterminada, reinstala con el comando anterior. El emulador también puede probar `http://127.0.0.1:8080/api/v1/health` en su navegador.

## 3. Recorrido de demostración

1. Inicia sesión como cuenta de evaluación `ALUMNO` y muestra recintos y disponibilidad.
2. Selecciona una fecha futura y bloque disponible; crea una reserva y verifica `PENDIENTE` en “Mis Reservas”.
3. Inicia sesión como `ADMIN`, abre solicitudes y aprueba o rechaza solo la solicitud de demostración creada para este recorrido.
4. Vuelve al perfil del alumno, actualiza/carga sus reservas y confirma el resultado. La actualización debe describirse como consulta/sondeo, no como tiempo real.
5. Inicia sesión como `SUPERVISOR`: muestra la lista global de reservas y aclara que no tiene controles de modificación.
6. Desde `ADMIN`, asigna el recinto creado al usuario `encargado`; entra como `ENCARGADO_RECINTO` y cambia el estado de ese recinto. No intentes cambiar uno no asignado: el servidor debe responder `403`.
7. En el perfil, cambia el nombre y selecciona una imagen desde el picker del sistema; explica que se guarda en el dispositivo y no se envía al servidor.
8. Si SMTP real está configurado, solicita recuperación, abre el deep link recibido y prueba una sola vez el token. Si no está configurado, no afirmes que se entregó un correo.
9. Si haces una prueba de chat, usa una reserva pendiente/aprobada dentro del horario permitido. Captura el chat desde ambos roles sin mostrar tokens.
10. Muestra salud, SQLite/volumen y clima solo si están disponibles; no uses las evidencias del PC para afirmar que el clima Android se validó.

Las cuentas demo y sus contraseñas deben mantenerse en el entorno de evaluación y fuera de commits, capturas públicas y servicios expuestos. El seed está deshabilitado por defecto y solo se permite para entornos `development`, `evaluation` o `test`; no hay una contraseña universal en el código.

## 4. Pruebas y recuperación segura

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :backend:test
.\gradlew.bat :app:assembleDebug
```

Para apagar el servicio sin quitar datos, usa `docker compose down` (sin `-v`). Mantén la terminal con `JWT_SECRET` solo mientras ejecutes Compose; no imprimas ni guardes el valor. La validación Docker limpia está actualmente bloqueada si Docker Desktop no expone el pipe del motor.
