# Guía reproducible de demostración local

## Requisitos

- Windows PowerShell, Docker Desktop iniciado y Android Studio/SDK instalados.
- Emulador Android en ejecución y proyecto `ReservaEM/app2` abierto.
- Conexión a Internet para descargar dependencias en un build frío y consultar Open-Meteo.
- Para demostrar recuperación de contraseña: SMTP de evaluación configurado en variables de entorno locales; sin ese servicio, el endpoint es genérico y no entrega correo.
- No ejecutar con datos reales ni publicar el backend. Compose enlaza el puerto únicamente a `127.0.0.1`.

## 1. Iniciar backend

Desde PowerShell, en la carpeta `ReservaEM\app2`, define `JWT_SECRET` fuera del repositorio y arranca el servicio con los seeds desactivados:

```powershell
$randomBytes = New-Object byte[] 48
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($randomBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($randomBytes)
$rng.Dispose()
docker compose config --quiet
docker compose up --build -d backend
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
```

La API debe responder `status: UP`. Conserva `JWT_SECRET` en un gestor/entorno privado estable para que tokens existentes sigan siendo verificables. El volumen `resem-data` contiene SQLite; no uses `docker compose down -v`. Si el build falla, conserva el texto final y revisa `docker compose logs --tail 80` sin copiar secretos.

En la instalación validada ya existen `encargado-demo@resem.local` (`ENCARGADO_RECINTO`) y `supervisor-demo@resem.local` (`SUPERVISOR`); el seed quedó desactivado y el usuario confirmó sus logins tras recrear el servicio. No vuelvas a ejecutarlo en esa base salvo que quieras actualizar las claves. En una instalación nueva, con el backend activo, ejecuta `scripts/seed-local-role-demo.ps1`; pedirá la contraseña de forma oculta y solo crea esas dos cuentas. `-ResetExistingPasswords` cambia las claves existentes y requiere autorización explícita. No escribas la clave en documentación ni en chat.

## 2. Conectar el AVD Android Studio

La ruta comprobada en el AVD actual es la predeterminada `http://10.0.2.2:8080/`; ejecuta `app` desde Android Studio con el dispositivo `Pixel_5` seleccionado. En este equipo ADB lo identifica como `emulator-5554` y la app accede a health/login sin un túnel reverse.

Si `10.0.2.2` falla en otro entorno, y tras verificar backend/health, prueba el método alternativo ADB reverse. Sustituye la ruta al SDK si es distinta:

```powershell
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse tcp:8080 tcp:8080
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse --list
```

Desde `ReservaEM\app2`, instala debug con la base del túnel alternativo:

```powershell
.\gradlew.bat installDebug "-PreservasApiBaseUrl=http://127.0.0.1:8080/"
```

Al reiniciar el emulador, vuelve a crear `adb reverse` solo si estás usando esa alternativa. Android Studio ▶ Run puede instalar de nuevo la URL predeterminada `10.0.2.2`; revisa `BuildConfig.RESERVAS_API_BASE_URL` antes de atribuir un fallo a las credenciales.

## 3. Recorrido de demostración

1. Inicia sesión como cuenta de evaluación `ALUMNO` y muestra recintos y disponibilidad.
2. Selecciona una fecha futura y bloque disponible; crea una reserva y verifica `PENDIENTE` en “Mis Reservas”.
3. Inicia sesión como `ADMIN`, abre solicitudes y aprueba o rechaza solo la solicitud de demostración creada para este recorrido.
4. Vuelve al perfil del alumno, actualiza/carga sus reservas y confirma el resultado. La actualización debe describirse como consulta/sondeo, no como tiempo real.
5. Inicia sesión como `SUPERVISOR`: muestra la lista global de reservas y aclara que no tiene controles de modificación.
6. Desde `ADMIN`, asigna el recinto creado a `encargado-demo`; entra con `encargado-demo` o su correo completo como `ENCARGADO_RECINTO` y cambia el estado de ese recinto. No intentes cambiar uno no asignado: el servidor debe responder `403`.
7. En el perfil, cambia el nombre y selecciona una imagen desde el picker del sistema; explica que se guarda en el dispositivo y no se envía al servidor.
8. Si SMTP real está configurado, solicita recuperación, abre el deep link recibido y prueba una sola vez el token. Si no está configurado, no afirmes que se entregó un correo.
9. Si haces una prueba de chat, usa una reserva pendiente/aprobada dentro del horario permitido. Captura el chat desde ambos roles sin mostrar tokens.
10. Muestra salud, SQLite/volumen y clima solo si están disponibles; no uses las evidencias del PC para afirmar que el clima Android se validó.

Las cuentas demo y sus contraseñas deben mantenerse en el entorno de evaluación y fuera de commits, capturas públicas y servicios expuestos. El seed está deshabilitado por defecto y solo se permite para entornos `development`, `evaluation` o `test`; no hay una contraseña universal en el código. Los alias `encargado`/`supervisor` de la tabla del README corresponden a otro seed; no los confundas con el par acotado `encargado-demo`/`supervisor-demo`.

## 4. Pruebas y recuperación segura

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :backend:test
.\gradlew.bat :app:assembleDebug
```

Para apagar el servicio sin quitar datos, usa `docker compose stop backend` o `docker compose down` (sin `-v`). Mantén `JWT_SECRET` en un entorno privado; no lo imprimas ni guardes en el repositorio. La última verificación local encontró Docker activo, health `UP` y volumen persistente montado; eso no demuestra despliegue público ni un backup.
