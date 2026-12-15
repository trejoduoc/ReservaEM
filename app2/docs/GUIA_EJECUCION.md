# Guía de ejecución local — ReSEM

Guía para Windows/PowerShell, Android Studio y Docker Desktop. Usa datos de demostración locales, nunca datos reales ni un puerto expuesto a Internet.

## Requisitos

- Android Studio con SDK y Platform-Tools instalados; el SDK observado en este equipo está en `C:\AndroidStudio`.
- Docker Desktop iniciado y el motor disponible.
- JDK/Gradle compatibles con el wrapper del proyecto (Gradle 9.6.0); Java 17 para el backend.
- Repositorio `ReservaEM` clonado; abrir `app2` como proyecto Android Studio.

## Iniciar backend

En PowerShell:

```powershell
Set-Location 'C:\ruta\al\repositorio\ReservaEM\app2'
$bytes = New-Object byte[] 48
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
docker compose up --build -d backend
docker compose ps
Invoke-RestMethod 'http://127.0.0.1:8080/api/v1/health'
```

Compose enlaza el servicio a `127.0.0.1:8080` y persiste SQLite en el volumen nombrado `resem-data`. `JWT_SECRET` debe mantenerse privado y estable entre reinicios si se desea preservar la validez de tokens existentes; no lo escribas en Git ni lo envíes por chat. Para detener el backend sin borrar datos: `docker compose stop backend`. No uses `docker compose down -v`.

### Cuentas locales de evaluación

En el volumen usado en esta validación existen y se comprobaron tras recrear el servicio:

- `encargado-demo` o `encargado-demo@resem.local` → `ENCARGADO_RECINTO`.
- `supervisor-demo` o `supervisor-demo@resem.local` → `SUPERVISOR`.

Usa la contraseña local que configuraste al ejecutar el seed; no se publica aquí. El proceso de seed quedó apagado. Para una instalación nueva, habilita solo los usuarios demo que necesites en un entorno `evaluation`, con contraseña introducida de manera segura, y desactiva el seed después. El script acotado está en `scripts/seed-local-role-demo.ps1`; su opción `-ResetExistingPasswords` cambia las claves de esas dos cuentas, por lo que no se debe usar salvo que se autorice explícitamente.

## Ejecutar Android Studio

1. En Android Studio, abre la carpeta `app2` y espera a que Gradle termine de sincronizar.
2. Selecciona la configuración `app` y el AVD existente de Android Studio en el selector de dispositivo.
3. Asegúrate de que Docker responde `UP` en health.
4. Ejecuta ▶ Run. La compilación debug predeterminada usa `http://10.0.2.2:8080/`, que quedó comprobada desde el emulador actual.

La guía con verificación de ADB y pasos de recuperación no destructiva está en [`GUIA_EMULADOR.md`](GUIA_EMULADOR.md). No arranques un segundo emulador ni uses `Wipe Data`.

## Ruta alternativa ADB reverse

Solo si `10.0.2.2` falla en otro entorno y tras comprobar Docker/health, se puede probar el túnel ADB documentado:

```powershell
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse tcp:8080 tcp:8080
& 'C:\AndroidStudio\platform-tools\adb.exe' reverse --list
```

No mezcles `127.0.0.1` con una instalación compilada para `10.0.2.2` sin revisar el `BuildConfig` efectivo. Para instalar por el túnel, ejecuta desde `app2`:

```powershell
.\gradlew.bat installDebug '-PreservasApiBaseUrl=http://127.0.0.1:8080/'
```

## Pruebas y APK debug

Desde `app2`:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat :backend:test
.\gradlew.bat assembleDebug
```

El APK se encuentra en `app/build/outputs/apk/debug/app-debug.apk`. Los resultados actuales y cobertura por alcance se registran en [`REPORTE_PRUEBAS.md`](REPORTE_PRUEBAS.md). La variante `release` continúa bloqueada hasta disponer de endpoint HTTPS y una llave nueva segura.
