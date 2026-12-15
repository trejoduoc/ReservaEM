# Guía del emulador Android Studio

## Estado comprobado

El AVD existente de Android Studio `Pixel_5` aparece como `emulator-5554` en estado `device`. Se instaló y abrió `com.sebatrejo.resem/.MainActivity`; la app llegó a Spring Boot con el valor compilado `http://10.0.2.2:8080/`. No se inició un emulador externo ni se creó otro AVD.

## Ejecutar desde Android Studio

1. Abre `ReservaEM\app2` en Android Studio.
2. En la barra superior elige la configuración de ejecución `app`.
3. En el selector de dispositivos elige el AVD Android Studio existente (el usuario confirma que el emulador integrado ya funciona).
4. Inicia Docker Desktop y verifica `http://127.0.0.1:8080/api/v1/health` desde el equipo.
5. Pulsa ▶ Run y observa la app en Running Devices. La URL debug predeterminada para el emulador es `http://10.0.2.2:8080/`.

No abras una configuración de otra aplicación, no lances un AVD adicional y no cambies la URL debug validada sin aislar primero el problema.

## Verificar ADB

En PowerShell:

```powershell
& 'C:\AndroidStudio\platform-tools\adb.exe' devices -l
```

El dispositivo elegido debe mostrar estado `device`, no `offline`. Para confirmar que la app instalada tiene la URL esperada, revisa `BuildConfig.RESERVAS_API_BASE_URL` en la variante debug generada o recompila con la configuración predeterminada y verifica el resultado antes de probar login.

## Si vuelve a quedar offline

Primero deja Docker y los datos del emulador intactos. En Android Studio abre `View > Tool Windows > Device Manager`, localiza el AVD original y, solo si ADB confirma `offline`, selecciona `Cold Boot Now`. Espera a que termine el arranque, confirma `device` con `adb devices -l`, vuelve a ejecutar `app` y prueba el health/login.

No uses `Wipe Data`, no borres el AVD y no abras un emulador externo. Si el arranque requiere una opción manual no descrita, detente antes de modificar el entorno y solicita ayuda.

## Túnel ADB alternativo

El método `adb reverse tcp:8080 tcp:8080` con la base `http://127.0.0.1:8080/` es una ruta alternativa. Si se usa, ambas partes deben coincidir: crear el reverse para el mismo dispositivo y compilar/instalar con `-PreservasApiBaseUrl=http://127.0.0.1:8080/`. El flujo actual comprobado utiliza `10.0.2.2`; Android Studio Run puede reinstalar con ese valor predeterminado.
