# Matriz inicial de cumplimiento — ReSEM

**Fecha de auditoría:** 13 de diciembre de 2026  
**Última actualización:** 15 de diciembre de 2026
**Base de código:** `ReservaEM/app2`  
**Regla de evidencia:** `VERIFICADO` requiere una ejecución reproducible; la presencia de código por sí sola se clasifica como `IMPLEMENTADO, PENDIENTE DE VALIDACIÓN` o `PARCIAL`.

## Actualización vigente — 15 de diciembre de 2026

Esta tabla breve es la referencia de estado general. El detalle de requisitos de abajo combina hallazgos iniciales y verificaciones posteriores; cualquier estado que contradiga esta actualización debe leerse como histórico, no como condición vigente.

| Área | Estado actual | Evidencia y límite |
|---|---|---|
| AVD y ejecución Android Studio | VERIFICADO | `emulator-5554` aparece `device`; se instaló y abrió la app en el AVD existente `Pixel_5`, sin iniciar otro emulador. |
| Integración Android–API | VERIFICADO | APK debug con base `http://10.0.2.2:8080/`; health `UP`; el usuario confirmó login/perfil y entrada de las dos cuentas de rol. La causa histórica del `401` inicial no quedó aislada. |
| Perfil y ajustes de texto | VERIFICADO POR EL USUARIO | Foto opcional/local; usuario confirmó perfil, selección de imagen y apariencia correcta de los títulos/textos revisados. No implica validación de todas las pantallas. |
| Cuentas de rol demo | VERIFICADO EN VOLUMEN LOCAL | `encargado-demo@resem.local` y `supervisor-demo@resem.local` autenticaron después de recrear el servicio; seeds desactivados. No son credenciales versionadas ni un seed portable automático. |
| Pruebas | VERIFICADO POR ARTEFACTOS XML 15/12 | 82 Android JVM, 39 backend y 4 instrumentadas: cero fallos, errores u omisiones. |
| Docker/SQLite | VERIFICADO EN EL CONTENEDOR LOCAL | Reconstrucción y health `UP`; `app2_resem-data:/data` montado y cuentas demo persistieron tras recrear el servicio. No demuestra backup ni multiinstancia. |
| Cobertura | VERIFICADA POR ALCANCE, NO GLOBAL | Scope 19 `ViewModel`/`Repository`: 98,44 % líneas / 91,14 % ramas; Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, backend 92,0 %/72,9 % y agregado Android JVM+backend 29,7 %/28,3 % (líneas/ramas). |
| APK debug | VERIFICADO | `apksigner` aceptó la firma debug; APK instalado en el AVD. No equivale a firma de distribución. |
| APK release | BLOQUEADO | No existe endpoint HTTPS ni credenciales de una llave nueva; la llave expuesta no se reutiliza. |
| Validaciones manuales y evidencia permanente | PARCIALMENTE VERIFICADO | El usuario confirmó Clima con datos y recuperación al volver la conexión, temas claro/oscuro/sistema, apertura del editor Calendar y visualización correcta de textos en ADMIN/Encargado. No hay capturas archivadas; no se probó Clima sin red. SMTP real, teléfono físico y release firmado siguen pendientes. |

## Alcance y fuentes

La fuente principal es el código y sus pruebas en `ReservaEM/app2`. Se revisaron la documentación, Gradle, Compose, manifests, implementaciones y tests. Se encontraron las pautas EFT DSY1105 de 2025 y el usuario confirmó que aplican a la evaluación 2026; no se localizaron documentos específicos de Parciales 4 y 5.

En la auditoría inicial del 13/12 el árbol tenía numerosos cambios locales sin confirmar (56 entradas en `git status --porcelain`); se preservaron. La revisión posterior del 14/12 observó nueve entradas, también preservadas; no se ejecutaron operaciones destructivas de Git.

## Versiones y configuración observadas

| Componente | Evidencia actual |
|---|---|
| Android | `applicationId` `com.sebatrejo.resem`; `compileSdk`/`targetSdk` 37; `minSdk` 24; AVD `Pixel_5` API 30 identificado como `emulator-5554 device` en la verificación final. |
| Kotlin / Android Gradle Plugin | Catálogo declara Kotlin 2.2.10 y AGP 9.5.3; hay reportes separados de cobertura host e instrumentada. |
| Gradle | Wrapper 9.6.0. |
| Java | Java de la consola 26; Gradle daemon fijado a Java 25; backend configurado con toolchain Java 17 y Docker usa JRE 17 para ejecución. |
| Spring Boot | 3.5.16, declarado en `backend/build.gradle.kts`. |
| Docker | CLI 29.8.2 observada; la imagen de build usa Gradle 9.9.3/JDK 25. |
| Persistencia | SQLite y dialecto Hibernate SQLite en ejecución; H2 es dependencia y base de datos de pruebas de integración, no base de reservas de producción. |
| Dependencias Android | Retrofit 2.11.0, Gson, OkHttp 4.12.0; hay versiones duplicadas/antiguas entre el catálogo y dependencias declaradas directamente. |

## Matriz de requisitos

| Área / requisito | Estado | Evidencia actual | Brecha o siguiente verificación |
|---|---|---|---|
| Arquitectura nativa Kotlin, Compose y Material 3 | IMPLEMENTADO; PARCIALMENTE VERIFICADO | `app/src/main`, `:app:assembleDebug` y ejecución del APK en el AVD. El usuario confirmó perfil, foto, algunos títulos/pantallas y funcionamiento de los tres temas. | Aún falta recorrer y archivar evidencia de todas las pantallas, estados y accesibilidad; no hay captura de temas ni revisión específica de login/contraste. |
| MVVM y Repository | PARCIAL | `AuthViewModel`, `WeatherViewModel`, `ReservationRepository`; varias pantallas ejecutan solicitudes Retrofit directamente desde composables. | Auditar ciclo de vida, errores y acceso a datos; evitar una refactorización masiva. |
| Spring Boot REST y contratos DTO | IMPLEMENTADO; SUITES VERIFICADAS | Controladores `auth`, `reservations`, `recintos`, `chat`; las 39 pruebas backend pasaron el 15/12. Contrato vigente en `docs/API_ENDPOINTS.md`. | SMTP real permanece pendiente; las rutas críticas privadas y de autenticación tienen cobertura automatizada. |
| SQLite como persistencia vigente | VERIFICADO (reinicio local) | `application.properties`, `SQLitePersistenceTest`, volumen `app2_resem-data:/data` en Compose; tras reiniciar el contenedor, health volvió a `UP`, se conservó el catálogo de 14 recintos y la API recuperó las 4 reservas propias del alumno. | Evidencia para este volumen/instancia; no verifica recuperación ante pérdida del volumen ni despliegue multiinstancia. |
| Firebase / Firestore fuera del flujo vigente | VERIFICADO (por inspección estática) | Las referencias encontradas en `ChatScreen.kt` y `ReservationRepository.kt` están dentro de comentarios; el `ChatScreen` activo deriva a pantallas REST. La dependencia Firebase del catálogo no se usa en `app/build.gradle.kts`. | Identificar y etiquetar los restos históricos; no reincorporar Firebase como fuente de reservas. |
| Registro público no puede asignar ADMIN | VERIFICADO (pruebas de integración) | `AuthService.registrar` asigna literalmente `ALUMNO`; `AuthFlowTest` envía `rol: ADMIN` y comprueba `ALUMNO`. Un alumno también recibe `403` al intentar cambiar el estado de un recinto (`ReservaControllerTest`). | Mantener pruebas de permisos directos para cada endpoint administrativo nuevo. |
| BCrypt y JWT con expiración | IMPLEMENTADO; TESTS DE BACKEND APROBADOS | `SecurityConfig`, `AuthService`, `JwtService`, `JwtAuthenticationFilter`; suites backend aprobadas. | La causa del `401` observado antes del rebuild no quedó aislada; si reaparece, revisar su causa sanitizada sin quitar la expiración. |
| Sesión cifrada, cierre y expiración | IMPLEMENTADO; PARCIALMENTE VERIFICADO | `SessionStore` cifra datos; los tests verifican la limpieza tras `401`; login y perfil se confirmaron tras reconstruir el backend. | Reproducir visualmente la expiración con token vencido; el `401` anterior se resolvió tras rebuild sin determinar la causa. |
| Cuentas de demostración | VERIFICADO | El seed está deshabilitado por defecto y restringido a entornos permitidos; exige `DEMO_USERS_PASSWORD` local de 8–72 caracteres (máximo 72 bytes UTF-8) y sincroniza los alias demo solo al habilitarse. `AuthFlowTest` autentica con el valor de prueba configurado; `DemoUsersBootstrapTest` cubre entorno, contraseña vacía, corta y límites superiores. | Mantener las credenciales locales fuera de Git y no habilitar el seed en servicios públicos. |
| Cuatro roles y privilegios | BACKEND VERIFICADO; UI PARCIALMENTE VERIFICADA | Los tests verifican las denegaciones/asignaciones; el usuario confirmó login alumno, Encargado y Supervisor, y revisó texto en ADMIN/Encargado. | Falta una pasada visual completa por acciones y permisos de los cuatro roles. Solo `ADMIN` asigna encargados; el supervisor no muta. |
| Consulta de recintos y cambios de estado | VERIFICADO (API/MockMvc) | El alumno recibe `403`; el admin cambia el estado; un recinto en mantención devuelve disponibilidad `CERRADO` y rechaza nuevas reservas (`ReservaControllerTest.onlyAdminCanChangeVenueStateAndUnavailableVenuesRejectBookings`). | Falta comprobar visualmente el refresco en el cliente alumno. |
| Disponibilidad mensual, cupos y bloques | PARCIAL | Backend calcula disponibilidad; tests verifican cupos agotados, estado desconocido conservador y cierre por mantención. La reserva valida bloques de una hora, inicio cada 30 min y horario 08:00–20:00. | Añadir casos de borde de calendario Android/API, último bloque, formatos, fechas pasadas y capacidad con intervalos parcialmente solapados. |
| Solapamiento y restricciones de propiedad | PARCIAL | `ReservaService` comprueba intervalos/propietario; tests API cubren acceso ajeno, solapamiento del mismo alumno, cupo completo y aprobación vencida. | Añadir prueba de intento de borrar una reserva ajena y completar casos CRUD por rol. |
| Concurrencia para el último cupo | VERIFICADO (una instancia) | `SQLiteConcurrentReservationsTest` sincroniza dos peticiones al servicio con SQLite de archivo y pool de una conexión; exactamente una obtiene el cupo. | No acredita coordinación entre procesos/instancias; mantener el despliegue de demostración en una instancia. |
| Estados activos, desconocidos, cancelación y rechazo | VERIFICADO (API/MockMvc; aprobación y rechazo visuales) | Estado desconocido consume cupos; tests confirman que rechazo y cancelación liberan el bloque y que la aprobación vencida devuelve HTTP 409. En el Pixel 5 API 30, administración rechazó una solicitud de Cancha de Fútbol 1 del 16/12/2026, 18:00–19:00; el alumno la vio como `Rechazada` y la disponibilidad volvió a 12/12 cupos. También se aprobó visualmente la reserva demo del 15/12/2026. | Falta probar la cancelación desde la interfaz y revisar datos legados corruptos. |
| Chat de reserva | VERIFICADO (visual, ambos roles) | En el Pixel 5 API 30, el alumno envió “Hola prueba de chat”; administración contestó “Respuesta demo al alumno”. Ambos mensajes y sus remitentes se vieron después desde las dos sesiones. | La prueba fue sobre una reserva demo pendiente que luego se aprobó; cierres por rechazo, término del bloque o permisos temporales se sustentan en tests/código, no en esta comprobación visual. |
| Actualización de datos entre roles | VERIFICADO tras recargar sesión; sondeo implementado | Administración aprobó la reserva demo `Cancha de Fútbol 1`, 15/12/2026, 19:00–20:00; después de iniciar sesión como alumno, `Mis Reservas` la mostró `Aprobada`. `MisReservasScreen` consulta cada 20 s y las pantallas admin cada 30 s. El rechazo también se reflejó en el perfil del alumno después de consultar sus reservas. | No se observó el refresco automático en una pantalla abierta; es sondeo, no tiempo real. Falta validar visualmente la cancelación desde el alumno. |
| Asistente por reglas | IMPLEMENTADO, PENDIENTE DE VALIDACIÓN | Funciones en `BookingLogic.kt` y tests unitarios. | Revisar respuestas límite con datos reales de disponibilidad. |
| Open-Meteo | PARCIALMENTE VERIFICADO | `WeatherApi` usa un `OkHttpClient` público separado; MockWebServer confirma que no reenvía el JWT. La petición real desde PC devolvió `America/Santiago` y los 8 campos solicitados; el usuario confirmó datos en Android y recuperación tras restablecer la conexión. | No se probó el estado sin red ni se archivó captura; no se afirma cobertura de todos los errores. |
| Calendario del dispositivo | VERIFICADO POR EL USUARIO (EDITOR ABIERTO) | `CalendarEvent.kt`, test unitario y flujo `ACTION_INSERT`; el usuario confirmó que abrió el editor desde una reserva aprobada. | No hay captura archivada; la apertura no implica sincronización automática ni evento guardado. |
| Preferencias de tema claro/oscuro/sistema | VERIFICADO POR EL USUARIO | `MainActivity` persiste la selección y la paleta fuente usa tonos verde/dorado; el usuario confirmó que las tres opciones funcionan. | No hay captura archivada; falta revisar específicamente login, contraste y accesibilidad. |
| Conectividad emulador | VERIFICADO | AVD `Pixel_5`, `emulator-5554 device`, APK debug con base `http://10.0.2.2:8080/`; health `UP`; login/perfil confirmados por el usuario. No se usó `adb reverse`. | No se validó teléfono físico ni refresco automático en pantalla abierta. `adb reverse` queda como alternativa, no como la ruta actual. |
| Conectividad teléfono físico | PENDIENTE | Compose y backend predeterminados enlazan a loopback (`127.0.0.1`); un teléfono físico no puede usar `10.0.2.2`. | Documentar enlace LAN controlado, IP y regla de firewall; no exponer públicamente el backend. |
| Docker, health y persistencia | VERIFICADO EN CONTENEDOR LOCAL | El backend se reconstruyó/recreó; health respondió `UP`; `app2_resem-data:/data` siguió montado y los logins de ambas cuentas demo se verificaron tras reinicio. | Esta evidencia no cubre backup, pérdida del volumen ni operación multiinstancia; no ejecutar `down -v`. |
| Dependencias y versiones | PARCIAL | Versiones instaladas y declaradas inspeccionadas; el build actual pasa. | Alinear duplicados Android solo si un fallo o incompatibilidad reproducible lo requiere; no actualizar por barrido. |
| Pruebas Android y backend | SUITES APROBADAS | XML del 15/12: 82 Android JVM, 39 backend y 4 instrumentadas en `emulator-5554`, sin fallos, errores ni omisiones. | Mantener pruebas al cambiar código; quedan recorridos visuales complementarios y SMTP real. |
| Cobertura EFT ≥80 % | VERIFICADO en scope Android `ViewModel`/`Repository` | `:androidLogicCoverage` selecciona paquetes `ui/viewmodel` y clases `*Repository`: 19 clases, 98,44 % líneas y 91,14 % ramas. `:coverageSummary`: Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, backend 92,0 %/72,9 % y agregado host+backend 29,7 %/28,3 %. | Mantener el alcance explícito y recalcular al cambiar esa lógica. No presentar el agregado completo como cobertura global del 80 %. |
| APK release firmado e instalable | PARCIAL / BLOQUEADO | `app/build.gradle.kts` lee el `signingConfig` desde variables de entorno. La llave local `Documents\resem-release.jks` no se debe usar porque su contraseña quedó expuesta; se necesita una llave nueva con contraseña distinta. `:app:assembleDebug` pasó; sin variables, `:app:validateSigningRelease` falla por falta del archivo, como protección contra un release sin firma. | Crear una llave de distribución nueva fuera del repositorio, ingresar credenciales solo localmente, generar el release, verificar con `apksigner` e instalar. Resolver antes una URL y política de transporte válidas para release: el valor base es `http://10.0.2.2:8080/` y HTTP claro solo se permite en debug. |
| Documentación de entrega y evidencias | DOCUMENTACIÓN ACTUALIZADA; PAUTA ADICIONAL PENDIENTE | Ficha final, arquitectura, `API_ENDPOINTS.md`, guías de ejecución/emulador/defensa/demo, permisos, auditoría, evidencias, changelog, matriz, reporte y pendientes actualizados. | La EFT DSY1105 2025 está confirmada; no se localizaron instrucciones específicas adicionales P4/P5. Las capturas manuales no se inventan y no están archivadas. |
| Defensa individual de 15 minutos | PARCIAL | Se creó `docs/GUIA_DEFENSA.md` con agenda de 15 minutos, conceptos, rutas, preguntas y tres ejercicios progresivos. | Practicar oralmente y validar los ejercicios en una rama local; la guía no reemplaza la comprensión individual ni la pauta. |
| Historial y commits | PUBLICADO SELECTIVAMENTE; TRELLO PENDIENTE | Las mejoras autorizadas de código/documentación se publicaron en `main` (`713ba4c`, incorporadas en `1a04cde`). Se excluyeron preferencias personales `.idea` y la eliminación local de `informacion proyecto.txt`; commits remotos previos ya habían eliminado los archivos de pauta/PPT y se conservaron esas eliminaciones. | Verificar Trello y contribuciones auténticas; no publicar llaves, `.env`, bases de datos, APKs ni preferencias locales. |

## Hallazgos contra las pautas EFT DSY1105 disponibles

Los PDF `Temario/EFT_DSY1105_Encargo_ Estudiante.pdf` y `Temario/EFT_DSY1105_Presentación_ Estudiante.pdf` son pautas EFT DSY1105 de 2025; el encargo pondera 20 % y la presentación/defensa individual 80 %, con máximo de 15 minutos. El usuario confirmó que aplican a 2026. No se encontraron instrucciones adicionales específicas de Parciales 4/5.

| Criterio EFT 2025 | Estado en ReSEM | Evidencia | Brecha / siguiente paso |
|---|---|---|---|
| Cuatro roles con privilegios diferenciados | IMPLEMENTADO; BACKEND VERIFICADO, UI PARCIAL | Tests de autorización de backend; login alumno, Encargado y Supervisor confirmado por el usuario; texto de ADMIN/Encargado revisado. | Falta una pasada visual completa por acciones y permisos de cada rol. |
| Inicio de sesión, registro, recuperación de contraseña y modificación de perfil | IMPLEMENTADO; PARCIALMENTE VERIFICADO | Login/perfil y foto opcional confirmados; suites Android/back-end al cierre: 82/39 pruebas. | SMTP y entrega real siguen pendientes; falta validar deep link mediante remitente de evaluación. |
| Acceso a dos recursos nativos | PARCIALMENTE VERIFICADO POR USUARIO | Selector del sistema para galería y foto local privada de hasta 5 MB; el usuario confirmó selección de imagen y apertura del editor Calendar (`ACTION_INSERT`) desde una reserva aprobada. | No hay capturas archivadas; abrir el editor no demuestra que se haya guardado o sincronizado un evento. |
| Persistencia local diferenciada del backend | PARCIAL | Android persiste sesión cifrada y preferencia de tema; reservas, usuarios y mensajes se almacenan en SQLite del backend. No se encontró una base Android Room/SQLite ni persistencia local de datos de negocio. |
| Animaciones y retroalimentación visual | IMPLEMENTADO, PENDIENTE DE VALIDACIÓN | Hay `AnimatedVisibility` y transiciones en login, formularios y listas; falta confirmar su demostración fluida en el dispositivo de evaluación. |
| Cobertura de al menos 80 % de la lógica en ViewModel/Repository | VERIFICADO en el scope Android medido | `:androidLogicCoverage` 15/12: 19 clases, 98,44 % líneas y 91,14 % ramas, sin exclusiones personalizadas. | Mantener alcance y regenerar con `:androidLogicCoverage` al modificar clases objetivo. El agregado Android/backend es 29,7 %/28,3 % y no es el criterio de lógica. |
| APK firmado | BLOQUEADO | Sigue pendiente una llave de distribución no comprometida, firma, verificación e instalación reales; el release también requiere un endpoint HTTPS válido. Aunque la pauta EFT 2025 menciona incluir `.jks`, la llave privada no se publicará en GitHub: confirmar con el docente una forma segura de entrega. |
| Demostración y modificación durante la defensa | PARCIAL | La guía incluye agenda de 15 minutos, conceptos, código y tres ejercicios; el AVD está online y se validaron partes del flujo. | Practicar oralmente y validar los ejercicios; la guía no reemplaza la comprensión individual ni la pauta. |
| GitHub y Trello con participación auténtica | PARCIAL | Se publicaron selectivamente mejoras autorizadas en `main` (`713ba4c`, merge `1a04cde`); se conservaron fuera del push `.idea` local y la eliminación de `informacion proyecto.txt`. No se verificó Trello ni la distribución auténtica de contribuciones. No se inventan tareas o autores. |

## Diagnóstico inicial y orden de trabajo

El orden y los resultados de fases siguientes se conservan como registro de trabajo anterior. El estado vigente de dispositivos, pruebas, integración, documentación y bloqueos es el de la actualización al inicio de este archivo.

1. **FASE 0 — Auditoría:** matriz creada; pautas EFT DSY1105 2025 revisadas y su aplicación a 2026 confirmada por el usuario; no se encontraron documentos específicos de Parciales 4/5.
2. **FASE 1 — Estabilidad:** compilación, tests y lint fueron verificados; se separó el cliente público de Open-Meteo y un `401` autenticado borra sesión/emite evento de retorno a login. Falta validar visualmente una expiración real.
3. **FASE 2 — Integración y reglas:** se reprodujo y corrigió la aprobación de solicitudes vencidas; tests confirman denegaciones, mantención, propiedad, cupos, chat y concurrencia SQLite. Chat, aprobación/rechazo se observaron entre roles; la validación visual no demuestra el sondeo en una pantalla abierta.
4. **FASE 3 — Cobertura:** corrida del 15/12: 82 Android JVM, 39 backend y 4 instrumentadas; `:androidLogicCoverage` da 98,44 % líneas y 91,14 % ramas para 19 clases objetivo. El resumen completo registra 29,7 %/28,3 % Android JVM+backend y permanece bajo 80 %.
5. **FASE 4 — Docker:** rebuild, health, volumen y persistencia de las cuentas demo tras recrear el servicio quedaron verificados. El acceso desde teléfono físico, backup y operación multiinstancia siguen pendientes.
6. **FASE 5 — Release:** `signingConfig` usa variables locales, pero la llave indicada quedó comprometida y no debe usarse. Falta crear otra llave, build firmado, `apksigner`, instalación y acordar endpoint/transporte de release.
7. **FASE 6 — Entrega:** se añadieron/actualizaron ficha final, arquitectura, contrato API, demo, ejecución, emulador, matriz de permisos, defensa, auditoría, evidencias, changelog e índice histórico; la pauta P4/P5 adicional no está disponible y no se inventan capturas.
8. **FASE 7 — Defensa:** guía ReSEM y ejercicios graduales de Android, API y persistencia.
9. **FASE 8 — Auditoría final:** repetir builds/tests, cobertura, validación de artefacto y checklist; dejar explícitos los bloqueos externos.

## Evidencia reproducible ya disponible

- JUnit e instrumentación 15/12: 82/82 Android JVM, 39/39 backend y 4/4 instrumentadas, sin fallos/errores/omitidos. XML locales en `app/build/test-results/testDebugUnitTest/`, `app/build/outputs/androidTest-results/connected/debug/` y `backend/build/test-results/test/`.
- Build 14/12: `:app:assembleDebug` y `:backend:bootJar` pasaron; APK debug verificado e instalado. Docker se reconstruyó, health quedó `UP` y volumen permaneció montado.
- Cobertura 15/12: Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, JaCoCo backend 92,0 %/72,9 %, agregado ponderado host+backend 29,7 %/28,3 %. El scope `:androidLogicCoverage` mantiene 98,44 % líneas/91,14 % ramas en 19 clases. La suite instrumentada no se suma al agregado porque mediría código Android ya contado en JVM.
- Android Studio `Run app`: `adb devices -l` informó `emulator-5554 device`; el APK se instaló y abrió en el `Pixel_5` existente. No se borraron datos ni se inició otro AVD.
- SMTP de recuperación: tests integrados simulan entrega, token aleatorio/hash, expiración, un uso, cambio de clave e invalidación del JWT anterior. No hay un remitente real configurado; no se afirma entrega a buzón.
- Pixel 5 API 30: chat y aprobación/rechazo observados anteriormente; el usuario confirmó perfil/foto, login Encargado/Supervisor, títulos/textos revisados en ADMIN/Encargado, temas claro/oscuro/sistema y apertura del editor Calendar desde una reserva aprobada. No se archivaron capturas; la cancelación no se probó ni se alteró SQLite.
- Open-Meteo respondió desde el PC; el usuario confirmó datos en Android y recuperación al restablecer la conexión, pero indicó que no era necesario probar el estado sin red. Persistencia SQLite tras recreación y health se verificaron en el volumen local.
- Release: continúa bloqueado, sin HTTPS ni credenciales de una llave nueva. El APK debug, separado del release, pasó `apksigner verify` y se instaló; no utilizar el keystore cuya contraseña se expuso.
- La última integración visual no dejó capturas permanentes. Las mejoras autorizadas se publicaron selectivamente en `main` (`713ba4c`, merge `1a04cde`); las preferencias `.idea` y la eliminación local de `informacion proyecto.txt` no se publicaron. No se incluyeron secretos, keystores, artefactos ni APK.

## Decisiones y límites de esta auditoría

- Firebase/Firestore y H2 no se consideran arquitectura de ejecución de reservas. H2 se conserva únicamente para las pruebas que lo declaran.
- Se acredita ≥80 % de cobertura de líneas y ramas solo para el scope Android `ViewModel`/`Repository` indicado en el reporte. No se afirma cobertura global ≥80 %, firma release, prueba en teléfono físico ni sincronización en tiempo real.
- No se reinició Docker ni se manipularon datos/volúmenes durante FASE 0.
- La EFT DSY1105 2025 está disponible y su aplicación a 2026 fue confirmada; no se encontraron instrucciones adicionales específicas de P4/5.