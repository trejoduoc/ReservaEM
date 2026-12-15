# Ficha técnica final — ReSEM

**Actualizada:** 15 de diciembre de 2026

**Versión Android:** 1.0 (`debug`)

**Paquete:** `com.sebatrejo.resem`

## Propósito y alcance

ReSEM gestiona solicitudes de uso de recintos deportivos de la Escuela Militar. Los alumnos consultan disponibilidad y solicitan reservas; administración resuelve solicitudes; los encargados administran recintos asignados; el supervisor consulta reservas. La app móvil y la API son parte del mismo flujo. SQLite en el backend es la fuente de verdad de negocio.

Este documento describe la implementación observada en `app2`; no representa un despliegue público ni afirma que los pendientes externos estén resueltos. Los estados de cumplimiento y evidencia por requisito están en [`MATRIZ_CUMPLIMIENTO.md`](MATRIZ_CUMPLIMIENTO.md), las pruebas en [`REPORTE_PRUEBAS.md`](REPORTE_PRUEBAS.md) y el trabajo pendiente en [`PENDIENTES.md`](PENDIENTES.md).

## Resumen ejecutivo para informe y PPT

ReSEM está verificado para una demostración local en el AVD Pixel 5 de Android Studio, conectado a la API Spring Boot y SQLite en Docker. La corrida registrada aprobó 82 pruebas Android JVM, 39 de backend y 4 instrumentadas. La cobertura del alcance EFT `ViewModel`/`Repository` es 98,44 % en líneas y 91,14 % en ramas; el agregado Android JVM + backend es 29,7 %/28,3 %, por lo que no debe presentarse como cobertura global superior al 80 %.

El usuario confirmó que Clima muestra datos y se recupera al restaurar la conexión, que funcionan los temas claro/oscuro/sistema, que Calendar abre el editor y que los textos revisados de ADMIN/Encargado se ven bien. No se archivaron capturas y no se probó el estado de Clima sin conexión. El proyecto aún no está listo para distribución final: faltan un endpoint HTTPS y una llave nueva para el APK release; SMTP real también permanece pendiente.

## Arquitectura vigente

- Android nativo: Kotlin, Jetpack Compose, Material 3 y Navigation Compose.
- Cliente HTTP: Retrofit, Gson y OkHttp; sesión local cifrada y token JWT para llamadas a la API propia.
- Backend: Spring Boot, controladores REST, servicios de reglas/autorización y repositorios Spring Data JPA.
- Persistencia: SQLite en `/data/resem.db`, almacenada en el volumen nombrado `resem-data` de Docker Compose. H2 se usa en pruebas, no como almacenamiento de ejecución.
- Servicio externo: Open-Meteo para clima; su cliente no adjunta el JWT de ReSEM.
- Autenticación: contraseñas BCrypt, JWT firmado con secreto provisto fuera del código y autorización en servidor.

La separación MVVM/Repository es parcial: algunas pantallas llaman las interfaces Retrofit directamente. No se describe como una separación completa. El diagrama de componentes, las relaciones lógicas de datos y las limitaciones de transacciones están en [`ARQUITECTURA.md`](ARQUITECTURA.md).

## Tecnologías y versiones declaradas

| Componente | Versión o configuración observada |
|---|---|
| Kotlin | 2.2.10 |
| Android Gradle Plugin | 9.5.3 |
| Gradle wrapper | 9.6.0 |
| Android | `minSdk 24`, `compileSdk 37`, `targetSdk 37`; `versionCode 1`, `versionName 1.0` |
| Spring Boot | 3.5.16 |
| Java backend | Toolchain 17; imagen runtime JRE 17 |
| Retrofit / OkHttp | 2.11.0 / 4.12.0 |
| SQLite | Archivo en volumen Docker; pool configurado para una conexión |

Son versiones encontradas en los archivos de configuración y/o en los resultados de build; no se afirma una actualización uniforme de todas las dependencias Android.

## Funciones implementadas

- Registro público limitado al rol `ALUMNO`; login por correo o alias y perfil autenticado con edición de nombre.
- Roles `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`, autorizados en el backend.
- Consulta de recintos, disponibilidad, reservas, aprobación/rechazo, cancelación/eliminación autorizada y chat por reserva.
- Foto elegida mediante picker del sistema, guardada localmente en espacio privado por cuenta; no se envía al backend y es opcional.
- Clima Open-Meteo, asistente local de reglas y preparación de un evento para que el usuario confirme su apertura en Calendar.
- Recuperación de contraseña mediante enlace de un uso; el envío requiere SMTP, deshabilitado por defecto.

## Reglas esenciales y permisos

- `PENDIENTE` y `APROBADA` consumen capacidad; `RECHAZADA` libera cupo. El backend valida estado del recinto, fechas, bloques, solapamiento, capacidad y propiedad.
- Los bloques duran una hora, comienzan cada 30 minutos entre 08:00 y 19:00, y terminan como máximo a las 20:00.
- El backend prueba dos solicitudes simultáneas por el último cupo con SQLite de archivo, pool de una conexión y una sola JVM. No demuestra coordinación entre varias instancias.
- `ADMIN` administra solicitudes y asignaciones; `ALUMNO` opera sobre sus reservas; `ENCARGADO_RECINTO` modifica solo recintos asignados; `SUPERVISOR` tiene lectura limitada y no muta.

La matriz completa, basada en los controladores y pruebas, está en [`MATRIZ_PERMISOS.md`](MATRIZ_PERMISOS.md).

## Flujo de autenticación y reserva

1. Compose recoge correo/alias y contraseña; `AuthViewModel` solicita login a través de `AuthRepository`/Retrofit.
2. `POST /api/v1/auth/login` verifica BCrypt y devuelve JWT más el perfil. Android guarda la sesión cifrada; `ApiHttpClient` envía Bearer en la API propia.
3. Las pantallas consultan `/api/v1/auth/me`, recintos o reservas; un `401` autenticado expira la sesión local y devuelve a login.
4. El alumno envía `POST /api/v1/reservas`; `ReservaController` y `ReservaService` vuelven a validar cupos, solapamientos, fecha, recinto y rol antes de persistir en SQLite.
5. Administración resuelve una solicitud pendiente; el cliente vuelve a consultar y presenta el estado. Algunas pantallas usan sondeo; no es sincronización en tiempo real.

Contratos y modelos JSON documentados en [`API_ENDPOINTS.md`](API_ENDPOINTS.md).

## Ejecución e integración verificadas

- El emulador Android Studio existente `Pixel_5` apareció como `emulator-5554` en estado `device`; no se creó ni inició otro AVD.
- El APK instalado se compiló con `BuildConfig.RESERVAS_API_BASE_URL=http://10.0.2.2:8080/`. El login y `/api/v1/auth/me` funcionan desde la app tras reconstruir el backend. El usuario confirmó el acceso a Perfil, la selección de foto y los perfiles Encargado/Supervisor.
- Docker Compose publica el backend local en `127.0.0.1:8080`; health respondió `UP` y el contenedor conservó `app2_resem-data:/data` después de su recreación.
- Los usuarios locales `encargado-demo@resem.local` (`ENCARGADO_RECINTO`) y `supervisor-demo@resem.local` (`SUPERVISOR`) se verificaron tras reiniciar. El seed quedó desactivado; la contraseña no se almacena en esta documentación. Esos datos pertenecen al volumen de esta instalación.
- En la revisión manual del 15/12, el usuario confirmó datos y recuperación de Clima tras reconectar, funcionamiento de los tres temas, apertura del editor Calendar desde una reserva aprobada y presentación correcta de textos en ADMIN/Encargado. Son confirmaciones sin capturas archivadas; no acreditan el estado sin red ni todas las pantallas.

Los pasos reproducibles están en [`GUIA_EJECUCION.md`](GUIA_EJECUCION.md) y [`GUIA_EMULADOR.md`](GUIA_EMULADOR.md).

## Pruebas y cobertura

Resultados reejecutados el 15 de diciembre de 2026, consultados en los artefactos XML locales:

| Suite | Resultado |
|---|---:|
| Android JVM | 82/82, sin fallos, errores ni omisiones |
| Backend | 39/39, sin fallos, errores ni omisiones |
| Android instrumentado (`Pixel_5`, `emulator-5554`) | 4/4, sin fallos, errores ni omisiones |
| Build Android debug | `assembleDebug` completado; APK verificado con `apksigner` e instalado |
| Backend en Docker | Imagen reconstruida; health `UP`; volumen existente montado |

La medición de cobertura reportada por la tarea `:androidLogicCoverage` cubre 19 clases Android `ViewModel`/`Repository`: 98,44 % de líneas y 91,14 % de ramas. Como métricas separadas de `:coverageSummary`, Android JVM completo: 17,2 %/20,8 %; Android instrumentado: 7,4 %/4,6 %; backend JaCoCo: 92,0 %/72,9 %; agregado Android JVM + backend: 29,7 %/28,3 % (líneas/ramas). El agregado global **no** alcanza 80 % y no se confunde con el alcance ViewModel/Repository. Los porcentajes del resumen se conservan con el redondeo mostrado por Gradle; el reporte detalla alcance y comandos: [`REPORTE_PRUEBAS.md`](REPORTE_PRUEBAS.md).

## APK y distribución

- APK debug: `app/build/outputs/apk/debug/app-debug.apk`. Firma debug verificada e instalación comprobada en el AVD actual. Usa una URL local HTTP apropiada para este emulador; no es un APK de distribución.
- APK release firmado: **bloqueado**. No están configuradas credenciales nuevas de firma ni existe un endpoint HTTPS del backend.
- El keystore anterior se considera comprometido y no se reutiliza. Una llave nueva debe crearse y permanecer fuera de Git; HTTPS requiere infraestructura y dominio/certificado externos.

## Limitaciones y asuntos externos

- No se ha comprobado despliegue público, teléfono físico ni HTTPS.
- SMTP real no está configurado; los tests no prueban entrega a un buzón.
- La concurrencia probada cubre una JVM, no varios procesos/instancias.
- Clima, Calendar, temas y textos de ADMIN/Encargado recibieron confirmación manual reciente, pero no hay capturas archivadas; el estado sin red, cancelación visual y sondeo con pantalla abierta siguen pendientes.
- Confirmar con el docente el medio seguro para entregar firma/certificado privado si la pauta lo solicita. No publicar el `.jks`, contraseñas, JWT ni `.env`.
