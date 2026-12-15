# Estado del proyecto ReSEM

**Actualizado:** 15 de diciembre de 2026. La implementación vigente está en `app2`; comandos y operación están en [`app2/README.md`](app2/README.md) y [`app2/docs/GUIA_EJECUCION.md`](app2/docs/GUIA_EJECUCION.md).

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

- El AVD `Pixel_5` aparece como `emulator-5554 device`; se instaló y abrió la app debug. El usuario confirmó login/perfil y el acceso de Encargado/Supervisor; también indicó que los textos de las pantallas revisadas se ven correctamente.
- El backend Docker responde `UP` tras reconstrucción y el volumen `app2_resem-data:/data` continúa montado. Los dos perfiles locales demo sobrevivieron a la recreación y se verificaron; los seeds quedaron desactivados.
- Corrida del 15/12/2026: 82/82 pruebas Android JVM, 39/39 backend y 4/4 instrumentadas, sin fallos, errores ni omisiones. El APK debug pasó `apksigner verify` y se instaló en el AVD.
- Cobertura regenerada el 15/12: `:androidLogicCoverage` mide 19 clases Android `ViewModel`/`Repository` con 98,44 % de líneas y 91,14 % de ramas. `:coverageSummary`: Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, backend 92,0 %/72,9 % y agregado Android JVM+backend 29,7 %/28,3 % (líneas/ramas); el agregado global no alcanza 80 %.
- Pendientes: validaciones visuales de funcionalidades complementarias que no tienen evidencia actual, SMTP real, backend HTTPS, nueva llave release y APK release firmado. La llave comprometida no debe reutilizarse. La EFT DSY1105 2025 fue confirmada como aplicable; no se encontraron instrucciones adicionales específicas de P4/P5. Consulta `app2/docs/PENDIENTES.md`.

## Importante

El seed completo requiere `DEMO_USERS_ENABLED=true`, contraseña local y `APP_ENV=development`, `evaluation` o `test`; puede sincronizar las claves de siete alias reservados. Para el par de roles de esta demostración existe `scripts/seed-local-role-demo.ps1`, acotado a encargado y supervisor. Ambos mecanismos quedan desactivados tras su uso; nunca uses cuentas demo con datos reales ni expongas el backend.
