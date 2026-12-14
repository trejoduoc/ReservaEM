# Documentación técnica — ReSEM

Este documento describe la arquitectura vigente de la aplicación de reservas deportivas. El código está en `app2`; su [`README`](app2/README.md) contiene el arranque paso a paso, cuentas de demostración y estado de validación.

## 1. Propósito

ReSEM permite consultar recintos deportivos, solicitar bloques horarios, controlar cupos y dar seguimiento administrativo a las reservas. La app móvil es el cliente; el backend aplica las reglas y persiste el estado compartido.

## 2. Arquitectura

| Capa | Tecnologías y responsabilidad |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3 y Navigation Compose. Presenta flujos de alumno, administración, encargado y supervisor; MVVM es parcial. |
| Comunicación | Retrofit, OkHttp y Gson para la API; el backend local se configura para el emulador Android. |
| API | Spring Boot REST. Autentica usuarios, firma JWT y aplica permisos para `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`. |
| Persistencia | SQLite en el backend, montado en el volumen Docker `resem-data`; la API es la fuente de verdad. |
| Servicio externo | Open-Meteo entrega información meteorológica; no gestiona cuentas ni reservas. |

Firebase Authentication y Firestore ya no se usan en los flujos vigentes. No existe migración automática de sus cuentas o datos históricos.

## 3. Flujo de autenticación

1. El usuario inicia sesión con su correo; las cuentas de prueba también aceptan alias como `admin` o `alumno1`.
2. El backend verifica la contraseña con BCrypt y devuelve un JWT y el perfil/rol.
3. Android conserva el token y datos mínimos de sesión en almacenamiento cifrado; el perfil permite editar el nombre, no el rol ni correo.
4. Las solicitudes protegidas incluyen `Authorization: Bearer <JWT>`; la API deriva identidad y permisos del token, no de un rol enviado por la app.
5. El registro público siempre crea un usuario `ALUMNO`. Los roles de personal se aprovisionan mediante seed de evaluación o intervención controlada.

El encargado solo cambia disponibilidad/estado de recintos asignados; el supervisor consulta reservas sin mutarlas. `ADMIN` asigna encargados y resuelve solicitudes. Las cuentas de demostración adicionales son usuarios, no roles.

## 4. Flujo de reservas

1. La app consulta recintos y disponibilidad para una fecha.
2. El alumno solicita un bloque y la API valida horario, recinto activo, duplicados y cupos.
3. La solicitud se persiste en SQLite como `PENDIENTE`; las reservas pendientes y aprobadas ocupan cupos.
4. El alumno puede consultar o cancelar una reserva propia conforme a las reglas.
5. `ADMIN` puede cambiar el estado a `APROBADA` o `RECHAZADA`; al rechazar se libera la capacidad. `SUPERVISOR` tiene lectura solamente y `ENCARGADO_RECINTO` no resuelve reservas.
6. El chat queda asociado a la reserva; el alumno solicitante y `ADMIN` pueden conversar cuando está `PENDIENTE` o `APROBADA`, hasta el fin del bloque reservado.

## 5. Recursos y endpoints

- `POST /api/v1/auth/register` y `POST /api/v1/auth/login`: registro/login.
- `GET`/`PUT /api/v1/auth/me`, `POST /api/v1/auth/forgot-password` y `/reset-password`: perfil propio y recuperación por correo opcional.
- `GET /api/v1/recintos` y `/api/v1/recintos/{id}/disponibilidad`: catálogo y cupos.
- `GET /api/v1/recintos/encargados`, `PUT /api/v1/recintos/{id}/encargado`: asignación controlada por `ADMIN`.
- `/api/v1/reservas`: lectura/creación y operaciones por reserva; permisos de propietario o administrador.
- `GET /api/v1/mensajes/conversaciones` y `/api/v1/reservas/{id}/mensajes`: bandejas y mensajes autorizados por reserva.
- `GET /api/v1/health`: estado público de la API.

La tabla de endpoints con métodos, permisos y ejemplos se mantiene en `app2/backend/README.md`.

## 6. Seguridad, ejecución y límites

- Las contraseñas se almacenan como hashes BCrypt y los tokens son JWT firmados con un secreto externo al repositorio.
- Las cuentas demo (`admin`, `alumno`, `alumno1`, `alumno2`, `alumno3`, `encargado`, `supervisor`) requieren `DEMO_USERS_ENABLED=true`, una `DEMO_USERS_PASSWORD` local de 8–72 caracteres (máximo 72 bytes UTF-8) y `APP_ENV` en `development`, `evaluation` o `test`; por defecto el entorno es `production` y rechaza el seed. No existe una contraseña universal en el código.
- La recuperación por correo está desactivada por defecto. Con SMTP configurado, el token aleatorio se guarda como SHA-256, expira en 15 minutos, se consume una vez e invalida sesiones previas. La foto de perfil se guarda en almacenamiento privado local y no se envía al backend.
- Docker Compose enlaza el puerto a `127.0.0.1:8080`. La URL Android predeterminada es `10.0.2.2`, pero la conexión comprobada en este entorno usa `adb reverse tcp:8080 tcp:8080` y la base `http://127.0.0.1:8080/`. SQLite con una instancia es adecuado para una demostración local, no para alta disponibilidad o exposición pública.
- Open-Meteo es la única dependencia externa funcional documentada en el flujo actual.

## 7. Validación académica

El 14/12/2026 pasaron 79/79 tests Android JVM y 33/33 backend; las cuatro instrumentadas son de una corrida previa porque ADB está `offline`. `:androidLogicCoverage` mide 19 clases Android `ViewModel`/`Repository` con 98,44 % de líneas (189/192) y 91,14 % de ramas (72/79). Android completo está en 17,33 %/20,75 %, backend en 91,64 %/72,68 % y el agregado en 29,27 %/27,47 %. Docker clean build, SMTP real, release firmado e instalación visual de las nuevas pantallas siguen pendientes. La EFT DSY1105 2025 fue confirmada como aplicable; los documentos específicos P4/P5 no se encontraron. Consulta `app2/docs/REPORTE_PRUEBAS.md` y `app2/docs/PENDIENTES.md` para el estado detallado.
