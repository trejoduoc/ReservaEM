# Índice de evidencias académicas

Este documento separa artefactos reproducibles de verificaciones manuales y pendientes. No contiene capturas inventadas ni credenciales.

## Estado comprobado al 15/12/2026

| Requisito | Artefacto o confirmación | Estado |
|---|---|---|
| AVD / integración | `adb devices -l`: `emulator-5554 device`; APK debug con `10.0.2.2:8080`; health `UP` | Verificado; usuario confirma login/perfil |
| JVM Android / backend | XML en `app/build/test-results/testDebugUnitTest/` y `backend/build/test-results/test/` | Corrida 15/12: 82/82 y 39/39 sin fallos |
| Android instrumentado | `app/build/outputs/androidTest-results/connected/debug/TEST-Pixel_5(AVD) - 11.xml` | Corrida 15/12: 4/4 sin fallos, AVD `emulator-5554` |
| APK debug | `app/build/outputs/apk/debug/app-debug.apk` | Firma debug verificada con `apksigner`; instalado |
| Docker / volumen | Contenedor `app2-backend-1`, health y mount inspeccionados | `UP`; `app2_resem-data:/data` conservado tras recreación |
| Cuentas de rol demo | Confirmación del usuario y verificaciones de login del script | Encargado y Supervisor autenticaron después del reinicio; seed apagado |
| APK release | No existe endpoint HTTPS ni credenciales de una llave nueva | Bloqueado; no utilizar el keystore comprometido |

La cobertura se documenta por alcance en `REPORTE_PRUEBAS.md`; no se presenta el agregado global como ≥80 %. Las confirmaciones visuales del usuario no se convierten en capturas: no hay nuevas capturas archivadas en el repositorio.

## Evidencias automatizadas registradas

| Requisito | Artefacto local | Estado documentado |
|---|---|---|
| Tests Android JVM | `app/build/test-results/testDebugUnitTest/` | 15/12: 82/82 aprobados. |
| Tests Android instrumentados | `app/build/outputs/androidTest-results/connected/debug/` | 15/12: 4/4 en `emulator-5554`; el AVD fue autorizado y se ejecutó. |
| Tests backend | `backend/build/test-results/test/` | 15/12: 39/39 aprobados. |
| Kover Android JVM | `app/build/reports/coverage/test/debug/report.xml` y `index.html` | 15/12: módulo completo 17,2 % líneas / 20,8 % ramas. |
| EFT `ViewModel`/`Repository` Android | `:androidLogicCoverage`; XML `app/build/reports/coverage/test/debug/report.xml` | 15/12: 19 clases, 98,44 % líneas / 91,14 % ramas, sin exclusiones personalizadas. |
| Kover instrumentado | `app/build/reports/coverage/androidTest/debug/connected/report.xml` | 15/12: 7,4 % líneas / 4,6 % ramas; se informa por separado y no se suma de nuevo porque mide código Android ya incluido en la suite JVM. |
| JaCoCo backend | `backend/build/reports/jacoco/test/jacocoTestReport.xml` y `html/index.html` | 15/12: 92,0 % líneas / 72,9 % ramas. |
| Resumen | `docs/REPORTE_PRUEBAS.md` | Agregado Android JVM + backend: 29,7 % líneas / 28,3 % ramas; el alcance EFT de ViewModel/Repository supera 80 % en ambos contadores. |
| Docker/SQLite | Contenedor `app2-backend-1`, health y mount inspeccionados | Rebuild/recreación verificados; health `UP`; `app2_resem-data:/data` montado y cuentas demo autenticaron tras recreación. |
| Plugin buildSrc | Log de sesión local y `buildSrc/build/libs/buildSrc.jar` | Gradle local ejecutó `help --rerun-tasks`; jar incluye clase y descriptor. No acredita la imagen Docker. |
| Android Studio `Run app` | `adb devices -l` y `am start` | `emulator-5554 device`; APK debug instalado/abierto en `Pixel_5`. No se inició otro AVD ni se borraron datos. |

Los directorios `build/` son artefactos locales generados e ignorados; no deben incluirse en commits salvo requerimiento explícito. Reproduce los informes con los comandos de `REPORTE_PRUEBAS.md`.

## Evidencias manuales ya observadas (no archivadas)

- Pixel 5 API 30: autenticación y datos iniciales en perfiles alumno y administración.
- Chat bidireccional por reserva; mensajes y remitentes observados en ambas sesiones.
- Aprobación y rechazo desde administración; el alumno confirmó el estado tras volver a consultar.
- La validación cambió registros demo en SQLite y esos registros se conservaron; revisar el reporte antes de reutilizar la base.

Las capturas inspeccionadas durante las sesiones previas no se guardaron como artefactos permanentes. No se debe presentar una captura nueva como evidencia hasta obtenerla en el entorno real.

Confirmaciones manuales del usuario del 15/12/2026, sin capturas archivadas:

- Clima mostró datos con conexión y volvió a cargar tras restablecerla; el estado sin red no se probó.
- Los temas claro, oscuro y sistema funcionaron.
- Desde una reserva aprobada se abrió el editor de Calendar.
- La cancelación no se probó: el flujo elimina físicamente la reserva y no conserva un estado `CANCELADA`. El usuario no autorizó borrar el registro de prueba; no se modificaron reservas ni SQLite.

## Capturas y demostraciones pendientes

- [ ] Cancelación/liberación de cupo desde Android: no ejecutada porque la acción elimina el registro sin historial y el usuario no autorizó ese borrado.
- [ ] Refresco automático con pantalla abierta para confirmar el sondeo observado; no describirlo como tiempo real.
- [ ] Clima en Android: datos y recuperación confirmados por el usuario; falta probar el estado sin red y archivar evidencia.
- [ ] Temas claro/oscuro/sistema: funcionamiento confirmado por el usuario; falta captura y revisar la pantalla de login.
- [ ] Evento en calendario: editor abierto con reserva aprobada; falta archivar evidencia.
- [ ] Release firmado: instalación, apertura, endpoint HTTPS y hash SHA-256 del APK real.
- [x] Rebuild Docker, contenedor, health y persistencia después de recreación: el servicio respondió `UP`, el volumen `app2_resem-data:/data` se conservó y las cuentas demo autenticaron tras reinicio.
- [ ] Cotejar cualquier instrucción adicional específica de Parciales 4/5; la EFT DSY1105 2025 fue confirmada como aplicable.
- [ ] Validar visualmente las cuatro cuentas/roles, el perfil, selector de galería, Calendar y deep link de recuperación en Pixel.
- [ ] Validar recuperación con remitente SMTP real configurado localmente; las pruebas actuales usan SMTP simulado.

Al guardar una captura, registrar ruta, fecha, dispositivo, flujo, rol y qué se demuestra; recortar/ocultar correos, credenciales, tokens y datos personales.
