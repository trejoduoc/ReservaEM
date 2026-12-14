# Estado del proyecto ReSEM

**Versión vigente:** app Android en `app/` y backend Spring Boot en `backend/`. La guía principal es [`README.md`](README.md).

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

## Verificación y brechas

- Últimos resultados registrados (14/12/2026): 79/79 pruebas Android JVM y 33/33 backend; `assembleDebug` y `bootJar` reportados como correctos. Esta sesión no repitió pruebas ni builds; las cuatro instrumentadas corresponden a una corrida previa. Ver [`docs/REPORTE_PRUEBAS.md`](docs/REPORTE_PRUEBAS.md).
- Docker respondió `UP` y se verificó que el volumen conserva datos tras reiniciar el contenedor en la validación previa. `docker compose config --quiet` pasó con la configuración de seed nueva, pero Docker Desktop no expone el pipe del motor para reconstruir/verificar la imagen en esta sesión; Gradle local reconstruyó y cargó `buildSrc`.
- En sesiones anteriores se verificaron inicio de sesión en ambos roles, chat bidireccional, aprobación y rechazo. La validación visual e instrumentada actual queda pendiente hasta seleccionar desde Android Studio el emulador compacto solicitado; no usar el AVD Pixel 5 para esa verificación.
- `:androidLogicCoverage` (14/12): 19 clases Android `ViewModel`/`Repository`, 98,44 % líneas (189/192) y 91,14 % ramas (72/79). Android completo: 17,33 %/20,75 %; backend JaCoCo: 91,64 %/72,68 %; agregado: 29,27 %/27,47 %.
- Pendiente: validar el emulador compacto de Android Studio y ejecutar instrumentados, SMTP real, Docker clean build, APK `release` firmado con llave segura, backend HTTPS y evidencias académicas. El detalle está en [`docs/PENDIENTES.md`](docs/PENDIENTES.md).
- La pauta EFT DSY1105 2025 fue confirmada como aplicable; no se localizaron instrucciones adicionales específicas de P4/P5. La llave cuyo secreto se expuso no debe reutilizarse ni publicarse.
- Los datos históricos de Firebase no se importan automáticamente.

La ficha técnica vigente para pedir mejoras a ChatGPT es [`../../PROYECTO_DETALLE_TECNICO.md`](../../PROYECTO_DETALLE_TECNICO.md). La arquitectura, API, guía de demo y defensa están enlazadas desde [`README.md`](README.md); `ficha-tecnica-mejoras.md` documenta una etapa anterior con Firebase y no debe tomarse como arquitectura actual.
