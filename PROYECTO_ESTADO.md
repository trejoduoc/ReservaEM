# Estado del proyecto ReSEM

La implementación vigente está en `app2`. Este resumen es válido para la versión actual; los comandos y la guía de ejecución están en [`app2/README.md`](app2/README.md).

## Arquitectura actual

- Android nativo: Kotlin, Jetpack Compose, Navigation Compose y MVVM.
- API propia: Spring Boot con BCrypt, JWT y autorización de roles `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`.
- SQLite en Docker es la fuente de verdad para cuentas, asignaciones, recintos, reservas, estados, cupos y mensajes.
- Open-Meteo continúa como API externa de clima. Firebase Authentication y Firestore ya no se usan.

## Funcionalidades y cuentas de prueba

- Registro de alumnos por correo e inicio de sesión por correo o alias demo.
- Perfil propio (solo nombre editable) y selector Android de galería con foto local privada de hasta 5 MB.
- Recuperación por enlace de correo con token hash de un uso, vigencia de 15 minutos e invalidación de sesiones; SMTP real está desactivado por defecto.
- Consulta de recintos/disponibilidad, gestión de reservas y cupos en el servidor, administración de estados y chat por solicitud.
- Asistente local de preguntas frecuentes y preparación de eventos para calendario.
- Cuentas opcionales `admin`, `alumno`, `encargado` y `supervisor`, habilitadas solo en entornos locales/de evaluación con contraseña privada. El registro público siempre crea `ALUMNO`.

## Validación y pendientes

- Chequeo 14/12/2026: los comandos Gradle finalizaron con 58 tareas al día, sin volver a ejecutar tests ni builds. Resultados registrados previamente: 79/79 pruebas Android JVM y 33/33 backend; las cuatro instrumentadas son de una corrida anterior.
- Docker y persistencia del volumen se verificaron previamente; el rebuild limpio posterior compiló `buildSrc`, pero BuildKit se desconectó antes de completar la imagen. Docker Desktop dejó de responder al pipe y el estado actual del contenedor no pudo comprobarse. El `:backend:bootJar` local pasó.
- En sesiones anteriores se validaron inicio de sesión para ambos roles, chat bidireccional, aprobación y rechazo. La validación visual e instrumentada actual queda pendiente hasta seleccionar desde Android Studio el emulador compacto solicitado; no usar el AVD Pixel 5 para esa verificación.
- `:androidLogicCoverage` (14/12): 19 clases Android `ViewModel`/`Repository`, 98,44 % líneas (189/192) y 91,14 % ramas (72/79). Android completo 17,33 %/20,75 %, backend 91,64 %/72,68 % y agregado 29,27 %/27,47 %.
- Pendientes: validar el emulador compacto de Android Studio y ejecutar instrumentados, SMTP real, Docker clean build, APK release firmado seguro/HTTPS y evidencia manual. La llave cuyo secreto se expuso no debe reutilizarse ni publicarse. La EFT DSY1105 2025 fue confirmada como aplicable; no se encontraron instrucciones adicionales específicas de P4/P5. Consulta `app2/docs/PENDIENTES.md`.

## Importante

El seed requiere `DEMO_USERS_ENABLED=true`, `DEMO_USERS_PASSWORD` local de 8–72 caracteres (máximo 72 bytes UTF-8) y `APP_ENV=development`, `evaluation` o `test`; al habilitarlo, sincroniza la contraseña de alias reservados sin cambiar sus roles/nombres. No uses cuentas demo con datos reales. El backend está pensado para correr en local; no exponer la API ni usar esta configuración en producción.
