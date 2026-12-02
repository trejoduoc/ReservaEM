# ReSEM — Gestión de reservas deportivas

Aplicación Android para gestionar solicitudes de uso de recintos deportivos de la Escuela Militar. Este README describe el estado comprobado del proyecto y las brechas frente a las evaluaciones parciales 4 y 5.

## Funcionalidades disponibles

- Inicio de sesión con Firebase Authentication y navegación según el rol del usuario (`ADMIN` o alumno).
- Consulta en tiempo real de los recintos de Firestore y selección de fecha y horario para solicitar una reserva.
- Navegación inferior del alumno entre Inicio, Reservas y Mensajes; configuración de tema claro, oscuro o según el dispositivo.
- Cálculo de disponibilidad por cupos considerando reservas activas que se superponen en el horario.
- Creación, cancelación y rechazo de solicitudes con operaciones transaccionales en Cloud Firestore.
- Chats individuales por reserva entre el alumno solicitante y administración, solo para solicitudes pendientes/aprobadas vigentes dentro de la semana disponible.
- Limpieza de mensajes de reservas con más de una semana al abrir Mensajes; la reserva se conserva como historial.
- Asistente local basado en reglas con accesos rápidos para preguntas frecuentes sobre disponibilidad y reservas; no acepta consultas de texto libre ni utiliza un servicio de IA.
- Preparación de un evento para abrirlo en el calendario del dispositivo; el usuario debe confirmar su creación.
- Sección de clima actual de Santiago con temperatura, sensación térmica, humedad, precipitación y viento desde Open-Meteo.

Los documentos reales deben existir en la colección `recintos` de Firestore; los ejemplos del código no se cargan automáticamente.

## Tecnologías y arquitectura actual

- Kotlin, Jetpack Compose y Material 3.
- Navigation Compose para los flujos de alumno y administración.
- Organización Android con pantallas, modelos, lógica de reservas y `AuthViewModel`.
- Firebase Authentication para el acceso y Cloud Firestore para los datos actuales.
- Retrofit, OkHttp y Gson para Open-Meteo; también se agregó un cliente optativo para el contrato REST de reservas.
- Módulo Spring Boot con CRUD REST de demostración y persistencia local H2.
- Pruebas JVM con JUnit para lógica de reservas, mapeo de estados de recintos, preparación de eventos y conversión/códigos de clima.

Las pantallas principales de reservas siguen usando Firebase/Firestore. El cliente Retrofit y el microservicio Spring Boot de demostración están preparados, pero todavía no están conectados a esas pantallas ni desplegados en un servidor compartido; no se deben mezclar ambos almacenamientos.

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
5. Para reservas reales, crea documentos en `recintos` con los campos que consume la app, como `nombre`, `descripcion`, `estado` (`DISPONIBLE`, `MANTENCION` o `NO_DISPONIBLE`) y `cuposTotales`. La app normaliza variantes de mantención y no disponible; si el estado falta o no se reconoce, bloquea el recinto. Los recintos de ejemplo del código no se cargan automáticamente en Firestore.
6. Configura y prueba reglas de seguridad de Firestore antes de usar datos reales. Este repositorio no incluye reglas; los controles de la interfaz no protegen por sí solos la base de datos.

### Ejecutar pruebas y compilar

En Windows, abre una terminal en la carpeta `app2` y ejecuta:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`. Es un APK de pruebas, no un APK release firmado para publicación.

Para conocer las funciones y limitaciones actuales, revisa también `ficha-tecnica-mejoras.md`. `PROYECTO_ESTADO.md` es un documento histórico; su estado no describe la versión actual.

## Persistencia y datos

La aplicación consulta y modifica datos de Firestore. La lista del alumno, la vista administrativa de condiciones y el formulario de reserva escuchan cambios de `recintos` en tiempo real. Solo los recintos cuyo estado normalizado sea `DISPONIBLE` se pueden seleccionar; los estados ausentes o desconocidos se consideran no disponibles, y la creación vuelve a validar el estado y los cupos dentro de una transacción. Entre las colecciones utilizadas se encuentran `users`, `recintos`, `reservas` y `cupos_horarios`; los mensajes de cada chat están en `reservas/{id}/mensajes`. Las reservas activas (`PENDIENTE` y `APROBADA`) ocupan cupos; cancelar o rechazar una solicitud libera los cupos correspondientes mediante transacciones.

La limpieza de mensajes expirados ocurre al consultar la pantalla de Mensajes y depende de las reglas/permisos de Firestore. No se ejecuta en segundo plano si nadie abre la app; para garantizarla se necesita una Cloud Function programada. Las reglas de Firestore también deben aplicar en el servidor las restricciones de participantes y roles.

El módulo backend ya expone endpoints REST de demostración y Android tiene un cliente Retrofit configurable, aunque las pantallas aún no los consumen. La app también consulta condiciones meteorológicas a `https://api.open-meteo.com/`; esa API externa es independiente de la persistencia de reservas.

## Prueba manual del backend REST

El módulo `backend` contiene un CRUD de ejemplo (`GET`, `POST`, `PUT` y `DELETE`) con H2 en archivo local. Para probarlo en Windows, ejecuta desde la raíz:

```powershell
.\gradlew.bat -p backend test
.\gradlew.bat -p backend bootRun
```

El servicio escucha únicamente en `127.0.0.1:8080` y guarda su base en `backend/data/`, excluida de Git. En otra terminal, comprueba el estado con `Invoke-RestMethod http://127.0.0.1:8080/api/v1/health`. Para compilar el cliente Android apuntando al emulador Android Studio, usa `-PreservasApiBaseUrl=http://10.0.2.2:8080/`; esa dirección no funciona desde un teléfono físico ni desde otro computador.

La conexión HTTP sin cifrar solo está habilitada en la variante `debug`; `release` debe usar HTTPS. El backend actual no valida identidad ni roles, no aplica todavía la lógica transaccional de cupos y almacena los datos solo en ese computador. Por eso está ligado a loopback y **no debe exponerse a Internet ni usarse con datos reales**. El firewall de Windows no se modifica ni se elude; si bloquea una conexión local, usa una excepción autorizada por el administrador o despliega el servicio en un proveedor HTTPS aprobado. Las pantallas existentes continúan usando Firestore mientras no se implemente y valide una migración integral.

## Estado frente a las pautas de Parcial 4 y 5

| Requisito | Estado comprobado |
| --- | --- |
| Aplicación Kotlin con interfaz y flujos de reserva | Implementada; las pruebas/build deben repetirse en el entorno de entrega. |
| Microservicio Spring Boot y base de datos | CRUD de demostración implementado con H2 local; aún sin autenticación, cupos transaccionales ni despliegue compartido. |
| Integración móvil con CRUD del microservicio | Cliente Retrofit/OkHttp creado, pero aún no conectado a las pantallas; la persistencia activa sigue siendo Firestore. |
| API externa consumida con Retrofit y visible en la app | Implementada: sección de clima actual con datos de Open-Meteo; el endpoint respondió con los campos esperados. Falta validar la pantalla en un emulador/dispositivo. |
| Pruebas unitarias y cobertura mínima del 80% | Hay pruebas JUnit de lógica seleccionada; el porcentaje global no está medido ni demostrado. |
| APK release firmado y llave de distribución | Pendiente; se ha generado APK debug, no release firmado. No se debe subir una llave privada al repositorio. |
| GitHub, commits por integrante y planificación Trello | Rodrigo Zúñiga figura en la sección de colaboradores; commits por integrante y planificación Trello aún requieren evidencias del equipo. |
| Documentación de ejecución | Este README cubre el estado y los comandos actuales; faltan los datos reales del backend/API cuando se implementen. |

## Próximos pasos recomendados

1. Añadir autenticación Firebase verificada en el backend, autorización por rol y reglas transaccionales de cupos antes de exponerlo.
2. Desplegar el servicio con HTTPS y una base compartida; luego migrar y probar el flujo completo de Android sin escritura duplicada en Firestore.
3. Validar en un emulador/dispositivo la API externa y añadir pruebas de integración controladas si el entorno lo permite.
4. Ampliar las pruebas de lógica/repositorios y configurar una medición reproducible de cobertura para verificar el 80% requerido.
5. Configurar y validar un APK `release` firmado con una llave gestionada fuera del repositorio.
6. Completar la documentación de endpoints y pasos de despliegue, y reunir evidencias de GitHub/Trello y de la defensa individual.

## Pruebas

La verificación de esta actualización ejecutó `testDebugUnitTest` y `assembleDebug`, ambas finalizaron correctamente. Las pruebas incluyen el mapeo de estados de Firestore, pero no equivalen a una prueba de integración contra Firebase en producción ni demuestran cobertura del 80%.

## Colaboradores

- Rodrigo Zúñiga