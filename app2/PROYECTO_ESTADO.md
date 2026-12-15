# Estado del proyecto ReSEM

**Actualizado:** 15 de diciembre de 2026. App Android en `app/` y backend Spring Boot en `backend/`; la guía principal es [`README.md`](README.md).

## Arquitectura

- Android: Kotlin, Jetpack Compose, Navigation Compose, Retrofit/OkHttp y sesión cifrada localmente.
- Backend: Spring Boot, autenticación BCrypt/JWT y autorización en servidor para `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`.
- Datos: SQLite persistido en el volumen Docker `resem-data`; la API gestiona usuarios, asignaciones, recintos, reservas, disponibilidad/cupos y chat.
- Servicio externo: Open-Meteo para el clima. No se usa Firebase Authentication ni Firestore en los flujos vigentes.

## Funciones

- Registro de alumnos por correo y login por correo o alias demo.
- Perfil autenticado: solo nombre editable; el selector de galería guarda fotos localmente, en almacenamiento privado por cuenta y hasta 5 MB.
- Recuperación de contraseña por correo con token hash de un uso/15 minutos e invalidación de sesiones; SMTP real está desactivado por defecto y requiere configuración local.
- Catálogo de recintos, disponibilidad, reservas propias y aprobación/rechazo administrativo. El chat queda disponible para el alumno solicitante y `ADMIN` mientras la reserva esté `PENDIENTE` o `APROBADA` y hasta que termine el bloque; no se limita a la semana previa.
- Ayuda local basada en reglas, selección de tema, clima y preparación de evento de calendario.
- El backend crea 14 recintos de ejemplo cuando la tabla está vacía.

## Cuentas para demo

Se habilitan solo con `APP_ENV=development`, `evaluation` o `test`, `DEMO_USERS_ENABLED=true` y una `DEMO_USERS_PASSWORD` local de 8–72 caracteres (máximo 72 bytes UTF-8); por defecto `APP_ENV=production` y el backend rechaza el seed. Las contraseñas se almacenan con BCrypt. Al iniciar con el seed habilitado se sincroniza la contraseña de esos alias reservados sin cambiar sus roles ni nombres.

| Usuario | Rol |
| --- | --- |
| `admin` | `ADMIN` |
| `alumno` | `ALUMNO` |
| `alumno1` | `ALUMNO` |
| `alumno2` | `ALUMNO` |
| `alumno3` | `ALUMNO` |
| `encargado` | `ENCARGADO_RECINTO` |
| `supervisor` | `SUPERVISOR` |

Son cuentas locales de demostración y solo se habilitan de forma explícita en entornos permitidos; no deben usarse con datos reales ni en un servicio expuesto. Las contraseñas no se incluyen en la documentación versionada.

En el volumen local actual también existen `encargado-demo@resem.local` (`ENCARGADO_RECINTO`) y `supervisor-demo@resem.local` (`SUPERVISOR`), creados con `scripts/seed-local-role-demo.ps1`; el usuario confirmó sus logins tras recrear el servicio. No son los alias del seed general, el seed quedó desactivado y sus claves no se publican.

## Verificación y brechas

- Corrida del 15/12/2026: 82/82 Android JVM, 39/39 backend y 4/4 pruebas instrumentadas en `emulator-5554`; cero fallos, errores u omisiones. El APK debug se verificó con `apksigner` e instaló en el AVD.
- ADB identificó el AVD existente `Pixel_5` como `emulator-5554 device`. El paquete `com.sebatrejo.resem/.MainActivity` se abrió en el mismo dispositivo; URL compilada: `http://10.0.2.2:8080/`.
- Docker Desktop está activo; el backend reconstruido responde `UP` y mantiene `app2_resem-data:/data`. El usuario confirmó login y perfil alumno, inicio de sesión Encargado/Supervisor y visualmente aprobó los ajustes de texto en ADMIN/Encargado.
- Las cuentas locales `encargado-demo@resem.local` y `supervisor-demo@resem.local` se verificaron después de recrear el servicio. El seed quedó desactivado; la contraseña común no se consigna aquí.
- Cobertura regenerada el 15/12: `:androidLogicCoverage` cubre 19 clases Android `ViewModel`/`Repository`, con 98,44 % de líneas y 91,14 % de ramas. `:coverageSummary`: Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, backend JaCoCo 92,0 %/72,9 % y agregado Android JVM+backend 29,7 %/28,3 % (líneas/ramas); el agregado global queda bajo 80 %.
- Confirmaciones manuales del usuario: Clima cargó y se recuperó al volver la conexión; funcionaron los temas claro/oscuro/sistema; Calendar abrió el editor desde una reserva aprobada; los textos revisados de ADMIN/Encargado se ven bien. No se archivaron capturas y no se probó Clima sin red.
- Pendiente: HTTPS, nueva llave y APK `release` firmado/verificado/instalado; SMTP real, cancelación visual, sondeo con pantalla abierta y capturas permanentes. El detalle está en [`docs/PENDIENTES.md`](docs/PENDIENTES.md).
- La pauta EFT DSY1105 2025 fue confirmada como aplicable; no se localizaron instrucciones adicionales específicas de P4/P5. La llave cuyo secreto se expuso no debe reutilizarse ni publicarse.
- Los datos históricos de Firebase no se importan automáticamente.

La ficha final está en [`docs/FICHA_TECNICA_FINAL.md`](docs/FICHA_TECNICA_FINAL.md); la arquitectura, API canónica, guía de ejecución/emulador, permisos y defensa están enlazadas desde [`README.md`](README.md). `ficha-tecnica-mejoras.md` es un documento histórico Firebase/Firestore y no representa la arquitectura actual.
