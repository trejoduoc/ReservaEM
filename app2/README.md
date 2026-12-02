# ReSEM — Gestión de reservas deportivas

Aplicación Android para gestionar solicitudes de uso de recintos deportivos de la Escuela Militar. Este README describe el estado comprobado del proyecto y las brechas frente a las evaluaciones parciales 4 y 5.

## Funcionalidades disponibles

- Inicio de sesión con Firebase Authentication y navegación según el rol del usuario (`ADMIN` o alumno).
- Navegación entre recintos y selección de fecha y horario para solicitar una reserva.
- Navegación inferior del alumno entre Inicio, Reservas y Mensajes; configuración de tema claro, oscuro o según el dispositivo.
- Consulta de recintos, disponibilidad, listado, creación, aprobación, rechazo y cancelación de reservas mediante Retrofit y el backend Spring Boot.
- El backend valida permisos y cupos con Firebase Admin SDK y conserva Cloud Firestore como persistencia.
- Chats individuales por reserva entre el alumno solicitante y administración, solo para solicitudes pendientes/aprobadas vigentes dentro de la semana disponible.
- Limpieza de mensajes de reservas con más de una semana al abrir Mensajes; la reserva se conserva como historial.
- Asistente local basado en reglas con accesos rápidos para preguntas frecuentes sobre disponibilidad y reservas; no acepta consultas de texto libre ni utiliza un servicio de IA.
- Preparación de un evento para abrirlo en el calendario del dispositivo; el usuario debe confirmar su creación.
- Sección de clima actual de Santiago con temperatura, sensación térmica, humedad, precipitación y viento desde Open-Meteo.

Los recintos de ejemplo no sustituyen los documentos reales que deben existir en Firestore.

## Tecnologías y arquitectura actual

- Kotlin, Jetpack Compose y Material 3.
- Navigation Compose para los flujos de alumno y administración.
- Organización Android con pantallas, modelos, lógica de reservas y `AuthViewModel`.
- Firebase Authentication para el acceso; Retrofit y Gson para reservas, recintos y disponibilidad del backend.
- Cloud Firestore para chats y funciones auxiliares que todavía dependen de sus listeners.
- Retrofit y Gson también consultan la API externa Open-Meteo; la pantalla muestra estados de carga/error y permite reintentar.
- Pruebas JVM con JUnit para lógica de reservas, preparación de eventos y conversión/códigos de clima.

Las operaciones principales de reservas ya usan el backend REST. La disponibilidad que recibe el alumno incluye solo fecha y bloque ocupado, sin información personal; la autorización y la validación final de cupos se hacen en el servidor. La consulta meteorológica externa sigue siendo independiente del CRUD de reservas.

## Guía para integrantes del equipo

### Obtener y abrir el proyecto

El repositorio guarda esta aplicación dentro de la carpeta `app2`. Clona el repositorio y abre esa carpeta (no la carpeta contenedora) en Android Studio:

```powershell
git clone https://github.com/trejoduoc/ReservaEM.git
```

Se requiere Android Studio con el SDK solicitado por el proyecto y conexión a internet para descargar las dependencias de Gradle. También se puede abrir directamente `app2` si ya se tiene el repositorio clonado.

### Configurar Firebase para desarrollo

1. En Firebase Console, crea o usa el proyecto del equipo y registra una aplicación Android con el identificador `com.sebatrejo.resem`.
2. Habilita Email/Password en Firebase Authentication y crea la base de datos de Cloud Firestore.
3. Descarga el archivo de configuración de Firebase y guárdalo localmente como `app/google-services.json` dentro de `app2`. Este archivo está excluido de Git; no lo agregues al repositorio ni compartas claves privadas.
4. Crea la cuenta de cada integrante en Authentication y un documento `users/{UID}` en Firestore (usa como ID el UID de Authentication). Incluye `role` (`ADMIN` o `ALUMNO`), `nombre` y `correo`.
5. Para reservas reales, crea documentos en `recintos` con los campos que consume la app, como `nombre`, `descripcion`, `estado` (`DISPONIBLE`, `MANTENCION` o `NO_DISPONIBLE`) y `cuposTotales`. Los recintos de ejemplo del código no se cargan automáticamente en Firestore.
6. Configura y prueba reglas de seguridad de Firestore antes de usar datos reales. `firestore.rules` en este repositorio deniega todo acceso de cliente y sirve como regla restrictiva para el emulador local; no la despliegues como reglas de producción. El backend usa Admin SDK y valida autorización en cada endpoint.

### Ejecutar el backend Spring Boot

El backend está en `backend/`. Para producción, configura credenciales administrativas con permisos mínimos de Firestore y asigna `GOOGLE_APPLICATION_CREDENTIALS` a una ruta local fuera del repositorio; define también `FIREBASE_PROJECT_ID` y no publiques la clave JSON. Para desarrollo local no necesitas credenciales reales: el perfil `emulator` se conecta a Auth y Firestore Emulator. Los pasos, endpoints y ejemplos están en [`backend/README.md`](backend/README.md).

Con JDK 17 o superior, desde la raíz de `app2` ejecuta:

```powershell
.\gradlew.bat -p backend test
.\gradlew.bat -p backend bootRun
```

La documentación interactiva queda en `http://localhost:8080/swagger-ui.html`. El backend verifica los tokens de Firebase y aplica permisos por usuario/administrador; la app Android envía las operaciones principales de reserva mediante Retrofit.

La app usa por defecto `http://10.0.2.2:8080/`, dirección del equipo anfitrión desde Android Emulator. Para probar en un teléfono conectado a la misma red, sustituye la IP y ejecuta, desde la raíz:

```powershell
.\gradlew.bat '-PreservaApiBaseUrl=http://192.168.1.25:8080/' assembleDebug
```

La variante `debug` permite HTTP para desarrollo local. En `release` configura un endpoint HTTPS del backend y no publiques un servicio HTTP en una red no confiable.

Para levantar los emuladores locales de Firebase y probar el CRUD con usuarios y datos ficticios, sigue la sección **Prueba local con Firebase Emulator** de [`backend/README.md`](backend/README.md). La configuración usa el proyecto aislado `demo-reservaem` y no escribe en Firebase de producción.

### Ejecutar pruebas y compilar

En Windows, abre una terminal en la carpeta `app2` y ejecuta:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`. Es un APK de pruebas, no un APK release firmado para publicación.

Para conocer las funciones y limitaciones actuales, revisa también `ficha-tecnica-mejoras.md`. `PROYECTO_ESTADO.md` es un documento histórico; su estado no describe la versión actual.

## Persistencia y datos

El backend consulta y modifica las colecciones `recintos`, `reservas` y `cupos_horarios`; los mensajes de cada chat permanecen en `reservas/{id}/mensajes`. Las reservas activas (`PENDIENTE` y `APROBADA`) ocupan cupos; cancelar o rechazar una solicitud libera los cupos mediante transacciones del backend. Firebase Authentication sigue entregando el ID token que Retrofit envía como `Authorization: Bearer ...`.

La limpieza de mensajes expirados ocurre al consultar la pantalla de Mensajes y depende de las reglas/permisos de Firestore. No se ejecuta en segundo plano si nadie abre la app; para garantizarla se necesita una Cloud Function programada. Las reglas de Firestore también deben aplicar en el servidor las restricciones de participantes y roles.

Las pantallas principales de reservas usan Retrofit. El chat por reserva conserva consultas y escrituras directas a Firestore porque sus mensajes en tiempo real no forman parte del contrato REST; el asistente de disponibilidad también conserva su consulta auxiliar a Firestore.

## Estado frente a las pautas de Parcial 4 y 5

| Requisito | Estado comprobado |
| --- | --- |
| Diseño Material 3 y formulario validado | Implementados en Compose; la selección y el envío restringen fechas/horarios, y el backend vuelve a validar la reserva. Falta revisión funcional/visual en dispositivo. |
| Navegación y gestión de estado | Implementadas con Navigation Compose, estado Compose y ViewModels; falta evidencia de recorrido en dispositivo. |
| Almacenamiento local | Parcial: `SharedPreferences` conserva el tema elegido. Las reservas se guardan en Firestore a través del backend; no existe persistencia local/offline de reservas. |
| Microservicio Spring Boot y Firestore | Implementados en `backend/`; la configuración de Firestore/Auth Emulator ya está añadida, pero el CRUD integrado con el emulador aún no se ha ejecutado. |
| CRUD Android por Retrofit | Implementado en los flujos principales; falta validar crear, listar, aprobar/rechazar y cancelar con emuladores/Firebase de prueba y Android. |
| API externa consumida con Retrofit | Implementada: clima actual con Open-Meteo y pruebas de mapeo; falta validar visualmente la pantalla en un emulador/dispositivo. |
| Pruebas unitarias y cobertura mínima del 80% | Hay pruebas JVM Android/backend y pasan; el porcentaje global de cobertura no está medido ni demostrado. |
| APK `release` firmado | Pendiente: no hay configuración de firma ni APK `release` acreditado. La llave debe permanecer fuera del repositorio. |
| GitHub, commits por integrante y planificación Trello | Requiere evidencias del equipo; no se puede acreditar solo con el código local. |
| Documentación técnica | Este README, `ficha-tecnica-mejoras.md` y `backend/README.md` describen arquitectura, contrato REST y configuración local. Falta registrar el resultado del CRUD Emulator y el despliegue concreto del equipo. |

## Próximos pasos recomendados

1. Levantar Auth y Firestore Emulator y ejecutar las operaciones CRUD descritas en `backend/README.md`.
2. Probar desde Android, con usuarios alumno y administrador, la consulta, creación, aprobación/rechazo y cancelación de reservas.
3. Validar visualmente formularios, navegación y API externa en un emulador/dispositivo.
4. Configurar una medición reproducible de cobertura y demostrar el 80% requerido.
5. Configurar y validar un APK `release` firmado con una llave gestionada fuera del repositorio.
6. Registrar el despliegue real del equipo y reunir evidencias de GitHub/Trello y de la defensa individual.

## Pruebas

La aplicación Android se verificó previamente con `testDebugUnitTest` y `assembleDebug`. El backend se verificó con `.\gradlew.bat -p backend test`; sus pruebas unitarias no equivalen a una integración con Firestore real o Firebase Emulator ni demuestran cobertura global del 80%.