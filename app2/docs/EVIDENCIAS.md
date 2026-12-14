# Índice de evidencias académicas

Este documento separa artefactos reproducibles de verificaciones manuales y pendientes. No contiene capturas inventadas ni credenciales.

## Evidencias automatizadas registradas

| Requisito | Artefacto local | Estado documentado |
|---|---|---|
| Tests Android JVM | `app/build/test-results/testDebugUnitTest/` | 14/12: 79/79 aprobados. |
| Tests Android instrumentados | `app/build/outputs/androidTest-results/connected/debug/` | Última corrida: 4/4 en Pixel 5 API 30 (13/12); no repetida el 14/12 por estado ADB `offline`. |
| Tests backend | `backend/build/test-results/test/` | 14/12: 33/33 aprobados. |
| Kover Android JVM | `app/build/reports/coverage/test/debug/report.xml` y `index.html` | 14/12: módulo completo 17,33 % líneas / 20,75 % ramas. |
| EFT `ViewModel`/`Repository` Android | `:androidLogicCoverage`; XML `app/build/reports/coverage/test/debug/report.xml` | 14/12: 19 clases, 98,44 % líneas (189/192) / 91,14 % ramas (72/79), sin exclusiones personalizadas. |
| Kover instrumentado | `app/build/reports/coverage/androidTest/debug/connected/report.xml` | Evidencia previa: 8,0 % líneas / 4,6 % ramas; no se suma de nuevo al agregado porque mide las mismas clases Android. |
| JaCoCo backend | `backend/build/reports/jacoco/test/jacocoTestReport.xml` y `html/index.html` | 14/12: 91,64 % líneas / 72,68 % ramas. |
| Resumen | `docs/REPORTE_PRUEBAS.md` | Agregado Android JVM + backend: 29,27 % líneas / 27,47 % ramas; el alcance EFT de ViewModel/Repository sí supera 80 % en ambos contadores. |
| Docker/SQLite | `docs/REPORTE_PRUEBAS.md` | Compose/health/persistencia tras reinicio se verificaron previamente. El rebuild Docker actual no está acreditado. |
| Plugin buildSrc | Log de sesión local y `buildSrc/build/libs/buildSrc.jar` | Gradle local ejecutó `help --rerun-tasks`; jar incluye clase y descriptor. No acredita la imagen Docker. |
| Android Studio `Run app` | `adb devices -l` | Diagnóstico actual: `emulator-5554 offline`; `adb reconnect offline` y apagado ordenado ADB no lo recuperaron. No se borraron datos ni se lanzó otro AVD. |

Los directorios `build/` son artefactos locales generados e ignorados; no deben incluirse en commits salvo requerimiento explícito. Reproduce los informes con los comandos de `REPORTE_PRUEBAS.md`.

## Evidencias manuales ya observadas (no archivadas)

- Pixel 5 API 30: autenticación y datos iniciales en perfiles alumno y administración.
- Chat bidireccional por reserva; mensajes y remitentes observados en ambas sesiones.
- Aprobación y rechazo desde administración; el alumno confirmó el estado tras volver a consultar.
- La validación cambió registros demo en SQLite y esos registros se conservaron; revisar el reporte antes de reutilizar la base.

Las capturas inspeccionadas durante las sesiones previas no se guardaron como artefactos permanentes. No se debe presentar una captura nueva como evidencia hasta obtenerla en el entorno real.

## Capturas y demostraciones pendientes

- [ ] Cancelación de una reserva propia desde Android y confirmación de cupos/historial.
- [ ] Refresco automático con pantalla abierta para confirmar el sondeo observado; no describirlo como tiempo real.
- [ ] Clima en Android con respuesta Open-Meteo y estado de error/desconexión.
- [ ] Temas claro/oscuro/sistema y pantalla de login.
- [ ] Evento en calendario con reserva aprobada.
- [ ] Release firmado: instalación, apertura, endpoint HTTPS y hash SHA-256 del APK real.
- [ ] Rebuild Docker limpio, contenedor, health y persistencia después de reinicio.
- [ ] Cotejar cualquier instrucción adicional específica de Parciales 4/5; la EFT DSY1105 2025 fue confirmada como aplicable.
- [ ] Validar visualmente las cuatro cuentas/roles, el perfil, selector de galería, Calendar y deep link de recuperación en Pixel.
- [ ] Validar recuperación con remitente SMTP real configurado localmente; las pruebas actuales usan SMTP simulado.

Al guardar una captura, registrar ruta, fecha, dispositivo, flujo, rol y qué se demuestra; recortar/ocultar correos, credenciales, tokens y datos personales.
