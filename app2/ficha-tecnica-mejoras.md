# Ficha técnica de mejoras — Gestión de Reservas Escuela Militar

**Documento de apoyo para el informe y la presentación**

**Versión de la aplicación:** 1.0 (`debug`)

**Paquete Android:** `com.sebatrejo.resem`
**Fecha de actualización de esta ficha:** 2 de diciembre de 2026

> Esta ficha complementa la información inicial del proyecto y describe las mejoras incorporadas en la versión Android actual. La ficha `PROYECTO_ESTADO.md` del directorio de documentación corresponde a una etapa anterior del desarrollo.

## 1. Objetivo de las mejoras

Mejorar la experiencia de solicitud y administración de espacios deportivos, haciendo visible su disponibilidad y capacidad, evitando sobreasignar cupos en horarios superpuestos y facilitando la coordinación entre el alumno y administración. Se agregan, además, ayuda contextual para encontrar horarios y una opción para preparar el evento de reserva en el calendario del dispositivo.

## 2. Plataforma y arquitectura

| Elemento | Implementación |
| --- | --- |
| Plataforma | Aplicación nativa para Android |
| Lenguaje e interfaz | Kotlin y Jetpack Compose con Material 3 |
| Navegación y estado | Navigation Compose y patrón MVVM |
| API de reservas | Microservicio Spring Boot con endpoints REST; cliente Retrofit/Gson en Android |
| Persistencia de reservas | Cloud Firestore mediante Firebase Admin SDK en el backend; fuente principal para las reservas |
| Autenticación | Firebase Authentication; la app envía ID tokens Bearer y el backend resuelve el perfil/rol en Firestore |
| Persistencia auxiliar | Chats y algunas funciones de apoyo conservan acceso directo desde Android a Cloud Firestore |
| Almacenamiento local | `SharedPreferences` guarda el tema de la app; no hay almacenamiento offline/local para reservas |
| API externa | Open-Meteo para condiciones meteorológicas actuales; cliente Retrofit/Gson independiente del CRUD |
| Identificador de aplicación | `com.sebatrejo.resem` |
| Compatibilidad declarada | `minSdk 24`; `targetSdk 37` |
| URL local predeterminada | `http://10.0.2.2:8080/` para Android Emulator; se configura con `reservaApiBaseUrl` |
| Firebase Emulator | Configurado en `firebase.json`: Auth `9099`, Firestore `8080`, proyecto de prueba `demo-reservaem`; CRUD integrado aún no ejecutado |
| Distribución validada | APK `debug` para pruebas; no equivale a una versión `release` firmada |

## 3. Mejoras incorporadas

### 3.1 Interfaz y recintos

- Se aplicó una identidad visual deportiva en tonos verdes y dorados y se renovaron la portada y las tarjetas de recintos.
- Se incorporaron ilustraciones vectoriales referenciales según el tipo de espacio deportivo.
- Se incluyen 14 recintos de ejemplo con estado y capacidad, entre ellos canchas, gimnasio, piscinas y salas deportivas.
- Los estados contemplados son disponible, en mantención y no disponible. Por ejemplo, la Cancha de Fútbol 2 aparece en mantención y la Cancha de Tenis 2 como no disponible.
- Los ejemplos permiten distinguir espacios habilitados de aquellos que no deben aceptar nuevas solicitudes. Son datos de demostración; la disponibilidad real depende de los documentos configurados en Firestore.

### 3.2 Reservas y cupos

- El formulario ofrece bloques de una hora, con inicios cada 30 minutos entre las 08:00 y las 19:00. Por ello, dos bloques consecutivos pueden compartir media hora.
- El envío solo se habilita con fecha y bloque seleccionados, mientras el recinto y calendario estén disponibles y no exista otra solicitud pendiente igual. El backend vuelve a validar fecha futura, estado del recinto, permisos y cupos.
- Cada solicitud representa un cupo. El calendario obtiene del backend las ocupaciones anonimizadas por recinto y rango; Android calcula los cupos visibles a partir de la capacidad y de las solicitudes activas (`PENDIENTE` o `APROBADA`) que se solapan.
- La creación valida el estado del recinto y los cupos dentro de una transacción de Firestore ejecutada por Spring Boot. Si otra solicitud ocupa el último cupo en paralelo, el backend rechaza la operación.
- El alumno puede eliminar una solicitud propia pendiente o aprobada. El backend verifica la propiedad, elimina la solicitud y descuenta el cupo mediante una transacción.
- Si administración rechaza una solicitud pendiente, el backend cambia el estado y libera su cupo en una transacción. Las solicitudes aprobadas o pendientes cuentan como ocupación hasta que se cancelan o rechazan.

### 3.3 Comunicación por solicitud

- Cada solicitud dispone de una bandeja de mensajes asociada a su identificador, para mantener el contexto de la conversación.
- El alumno solicitante y administración pueden leer y enviar mensajes desde esa bandeja; los mensajes se almacenan en una subcolección de Firestore.
- Se eliminó el acceso a la conversación general que se creaba automáticamente al entrar a Mensajes. El listado se construye desde las reservas vigentes y cada hilo está vinculado a una solicitud específica.

### 3.4 Asistente de disponibilidad

- Se añadió un asistente local, basado en reglas y respuestas predefinidas, con accesos rápidos para consultar recintos con cupos, ventanas cerca del mediodía y cómo reservar.
- Se retiró el campo de texto libre porque el asistente no interpreta lenguaje general ni ofrece búsquedas nuevas; ante una consulta no reconocida, la lógica devuelve una orientación hacia las preguntas frecuentes en vez de presentar disponibilidad como respuesta a un tema ajeno.
- Puede sugerir ventanas cercanas al mediodía —por ejemplo, un bloque que comienza a las 12:30— y evita proponer horarios pasados para la fecha seleccionada.
- El asistente no utiliza un modelo de inteligencia artificial ni sustituye la confirmación de disponibilidad al enviar la solicitud.

### 3.5 Calendario

- Desde una reserva aprobada se puede abrir el editor de eventos/calendario disponible en el teléfono con los datos del bloque.
- El usuario revisa y confirma el evento en esa aplicación. La función no crea eventos en segundo plano ni implementa sincronización OAuth directa con una cuenta de Google.

## 4. Flujo funcional resumido

1. El alumno inicia sesión y selecciona un recinto habilitado.
2. Elige fecha y bloque; la aplicación presenta los cupos disponibles según la información consultada.
3. Al enviar, Android llama por Retrofit al backend; Spring Boot vuelve a validar estado y capacidad en una transacción de Firestore antes de guardar la solicitud.
4. El alumno puede seguir su estado, conversar con administración desde el chat de esa solicitud mientras sea elegible o eliminarla si continúa activa.
5. Administración revisa la solicitud, la aprueba o la rechaza; al rechazarla, el cupo se libera.
6. El asistente ayuda a localizar alternativas y, cuando la reserva está aprobada, el alumno puede preparar el evento de calendario.

## 5. Componentes técnicos relacionados

- `data/Models.kt`: estados, capacidades, recintos de ejemplo y bloques horarios.
- `data/BookingLogic.kt`: cálculo de intervalos/cupos y respuestas del asistente.
- `data/ReservationApi.kt`: contrato Retrofit, DTO JSON y envío del token Firebase Bearer.
- `data/ReservationRepository.kt`: capa de acceso Android para recintos, disponibilidad y operaciones REST de reservas.
- `backend/src/main/java/com/sebatrejo/resem/backend/api/`: controladores y DTO de los endpoints REST.
- `backend/src/main/java/com/sebatrejo/resem/backend/service/ReservationService.java`: autorización, consultas y transacciones de Firestore para reservas/cupos.
- `backend/src/main/java/com/sebatrejo/resem/backend/security/FirebaseAuthenticationFilter.java`: validación del ID token y resolución del rol.
- `ui/screens/ReservaFormScreen.kt`: selección de fecha y horario y envío de reservas.
- `ui/viewmodel/AuthViewModel.kt` y `ui/viewmodel/WeatherViewModel.kt`: estado de autenticación y consulta meteorológica expuesto a la interfaz.
- `ui/screens/MisReservasScreen.kt`: consulta y gestión de reservas del alumno.
- `ui/screens/AdminHomeScreen.kt`: revisión de solicitudes y acceso a sus bandejas.
- `ui/screens/SolicitudInboxScreen.kt`: conversación asociada a una solicitud.
- `ui/screens/ReservationChatsScreen.kt`: listado de conversaciones vigentes, una por reserva.
- `ui/screens/ChatbotScreen.kt`: asistente para dudas de disponibilidad y agendamiento.
- `MainActivity.kt`: navegación entre las pantallas de la aplicación.

### 5.1 Arquitectura y contrato REST

Flujo principal: `Pantallas Compose → ReservationRepository → ReservationApi (Retrofit/OkHttp) → FirebaseAuthenticationFilter → ReservationService → Cloud Firestore`. Firebase Authentication entrega la identidad; el backend verifica el ID token y toma el rol del documento `users/{uid}`. Open-Meteo es una integración aparte, y los chats continúan usando Firestore directamente desde Android.

Todas las rutas siguientes requieren `Authorization: Bearer <Firebase ID token>`, salvo `GET /api/health`:

| Método | Ruta | Comportamiento |
| --- | --- | --- |
| `GET` | `/api/recintos` | Lista recintos disponibles para la app. |
| `GET` | `/api/recintos/{id}` | Consulta un recinto. |
| `GET` | `/api/recintos/{id}/disponibilidad?desde=dd/MM/yyyy&hasta=dd/MM/yyyy` | Devuelve estado, capacidad y ocupaciones activas anonimizadas; acepta rangos de 1 a 31 días. |
| `GET` | `/api/reservas` | Devuelve las reservas propias del alumno o todas para `ADMIN`. |
| `GET` | `/api/reservas/{id}` | Consulta una reserva propia o accesible por `ADMIN`. |
| `POST` | `/api/reservas` | Crea una solicitud `PENDIENTE` y ocupa cupos en transacción. |
| `PATCH` | `/api/reservas/{id}/estado` | Administración aprueba o rechaza; rechazar libera cupos. |
| `DELETE` | `/api/reservas/{id}` | El propietario cancela una solicitud activa y libera cupos. |

La respuesta de disponibilidad no incluye nombres, correo ni identificador de usuario. Para configuración del servicio, credenciales y ejemplos JSON, consultar `backend/README.md`.

## 6. Verificación realizada

- `testDebugUnitTest --rerun-tasks`: finalizó correctamente, incluidas las pruebas del DTO Retrofit y normalización de roles.
- Suite de pruebas del backend ejecutada nuevamente con `--rerun-tasks` y finalizada correctamente.
- `assembleDebug`: compilación de la variante de depuración finalizada correctamente.
- `git diff --check`: señala una línea vacía adicional al final de `AdminHomeScreen.kt`; también informa conversiones LF/CRLF propias de Windows.
- Pruebas existentes incluyen validación de fechas/horarios de calendario y lógica de disponibilidad, sugerencias de horario y exclusión de horas pasadas.
- Tamaño del APK de depuración generado: **17.413.791 bytes** (aproximadamente **16,6 MiB**).

## 7. Consideraciones y trabajo pendiente

- Se añadieron `firebase.json`, `.firebaserc`, `firestore.rules` y el perfil `emulator` del backend. Firebase CLI no estaba disponible y el intento de prepararla con `npx` no terminó; apareció un aviso de una dependencia que declara Node 20/22/24, mientras el entorno tiene Node 26. Por tanto, el CRUD y las transacciones aún no se han probado contra Emulator; conviene repetir con una versión de Node compatible.
- El backend pasó `.\gradlew.bat -p backend test` en esta actualización; las pruebas unitarias y la compilación no equivalen a una prueba integrada de Firestore.
- El almacenamiento local comprobado solo conserva el tema con `SharedPreferences`; si la pauta exige reservas disponibles sin conexión, falta implementar persistencia local (por ejemplo, Room) y sincronización.
- Firebase Admin SDK del backend no está limitado por las reglas cliente de Firestore: el servicio debe validar cada operación y la cuenta de servicio debe tener permisos mínimos. Los chats siguen siendo acceso directo desde Android y requieren reglas Firestore comprobadas para participantes y roles.
- Los recintos de ejemplo y sus capacidades no reemplazan la configuración real de documentos en Firestore.
- El APK generado es de depuración para pruebas/instalación manual. Para publicar se requiere una compilación `release`, firma protegida y URL HTTPS desplegada configurada en `reservaApiBaseUrl`.
- La integración de calendario entrega un borrador al calendario del dispositivo; no se presenta como sincronización automática ni conexión directa con Google Calendar.

## 8. Texto breve para incorporar al informe

Se desarrolló ReSEM, una aplicación Android nativa en Kotlin y Jetpack Compose para gestionar reservas deportivas. La app usa Retrofit para consultar recintos, disponibilidad y reservas en un microservicio Spring Boot; el backend autentica cada solicitud con ID tokens de Firebase y persiste las reservas en Cloud Firestore, validando permisos y cupos con transacciones para evitar sobreasignaciones. Firebase Authentication continúa gestionando el acceso, mientras los chats por solicitud conservan una integración directa con Firestore y Open-Meteo entrega el clima como servicio externo independiente. Se añadieron además un asistente local de preguntas frecuentes y la preparación de eventos para el calendario del dispositivo. Las pruebas unitarias y la compilación Android/backend se validaron localmente; aún se requiere probar operaciones contra Firestore Emulator o Firebase de pruebas y validar visualmente la app en un dispositivo.

## 9. Esquema sugerido para diapositivas

1. **Problema y objetivo:** reservar espacios deportivos con disponibilidad visible y reglas claras para alumno y administración.
2. **Arquitectura:** Android/Compose → Retrofit → Spring Boot → Firestore; Firebase Authentication y API meteorológica Open-Meteo.
3. **Seguridad:** ID token Bearer, rol leído desde `users/{uid}`, separación de permisos de alumno y administración.
4. **Flujo de reserva:** disponibilidad anonimizada, bloques de 60 minutos con inicios cada 30, transacciones y liberación de cupos.
5. **Funciones complementarias:** chats ligados a reserva, asistente local, clima y preparación de evento de calendario.
6. **Pruebas, límites y próximos pasos:** suites unitarias/build; falta integración con Firestore de prueba, revisión visual, cobertura del 80 % y release firmado.

## 10. Entrega del APK

El APK de depuración generado para pruebas queda en `app/build/outputs/apk/debug/app-debug.apk`. No es un paquete `release` firmado para publicación.

## 11. Bitácora de avances frente a Parcial 4 y 5

Esta sección registra el estado comprobado en cada avance. Se actualizará junto con la ficha cada vez que se incorpore una mejora, indicando qué se hizo, cómo se verificó y qué conceptos conviene poder explicar en la defensa.

> Los avances 1–6 y sus tablas documentan estados anteriores a la integración del backend. El estado vigente se resume en las secciones 2–9 y en el Avance 7.

### Avance 1 — Línea base y preparación de pruebas (2 de diciembre de 2026)

- **Revisión de la pauta:** Parcial 4 solicita app funcional, microservicio propio Spring Boot con base de datos activa y endpoints, consumo desde Android con Retrofit, una API externa, pruebas con cobertura mínima del 80 %, APK firmado y evidencia de GitHub/Trello. Parcial 5 es una defensa individual de 15 minutos que incluye explicar la arquitectura, ejecutar una prueba y hacer una modificación funcional en vivo.
- **Documentación:** se añadió `README.md` con el estado comprobado y una matriz de requisitos; `PROYECTO_ESTADO.md` quedó identificado como documento histórico porque sus pendientes no describían la app actual.
- **Pruebas:** se agregaron 12 casos de borde para lógica de horarios, cupos, solapamientos, sugerencias de disponibilidad y fechas. La tarea `testDebugUnitTest` finalizó correctamente; este resultado no demuestra por sí solo el 80 % de cobertura.
- **Arquitectura actual verificada:** Firebase Authentication gestiona el acceso y Cloud Firestore conserva las reservas. `ReservationRepository.kt` ejecuta operaciones transaccionales en Firestore; todavía no hay módulo Spring Boot ni cliente Retrofit en el proyecto.
- **Decisión confirmada:** se mantiene Firebase Authentication para inicio de sesión. Las pautas revisadas exigen una base de datos activa para el microservicio, pero no nombran SQLite como tecnología obligatoria; por eso SQLite es una alternativa de implementación, no una condición de la rúbrica.
- **Pendiente siguiente:** definir e implementar el primer flujo vertical del microservicio (modelo, persistencia, endpoints, consumo Android y prueba), asignando una única fuente oficial a cada dato para no crear reservas divergentes en Firebase y en el backend.

### Conceptos que debo poder explicar

| Concepto | Explicación aplicada al proyecto |
| --- | --- |
| Microservicio | Backend independiente que ofrece una función mediante HTTP. En esta evaluación debe existir un servicio propio Spring Boot; Firestore por sí solo no lo reemplaza. |
| API REST y endpoint | Contrato de comunicación y dirección/operación concreta, por ejemplo `GET /api/reservas` para consultar recursos. La respuesta suele ser JSON y debe usar códigos HTTP coherentes. |
| CRUD | Crear (`POST`), consultar (`GET`), modificar (`PUT`/`PATCH`) y eliminar (`DELETE`). La pauta busca demostrar esas operaciones desde la aplicación, no solo definirlas. |
| Retrofit | Cliente HTTP para Android que transforma interfaces Kotlin en solicitudes al backend. Recibe respuestas o errores; no es una base de datos ni el backend mismo. |
| API externa | Servicio de un tercero, independiente del microservicio propio; por ejemplo, clima para planificar el uso de recintos. Debe consumirse y mostrarse sin reemplazar el CRUD de reservas. |
| Firebase Authentication y Firestore | Authentication comprueba la identidad de la persona; Firestore almacena documentos. Son servicios distintos: mantener el inicio de sesión no obliga a que las reservas sigan guardándose en Firestore. |
| Fuente oficial de datos | Lugar que manda sobre un tipo de dato. Si dos sistemas aceptan cambios sobre la misma reserva sin sincronización, pueden mostrar estados distintos; se debe definir quién escribe y quién consulta cada dato. |
| MVVM y Repository | MVVM separa interfaz, estado/lógica de presentación y datos. `ReservationRepository` media entre las pantallas Android y Retrofit para aislar la UI de HTTP. |
| Transacción | Grupo de operaciones que se confirma completo o no se confirma. El backend usa transacciones de Firestore para validar y actualizar cupos ante solicitudes simultáneas. |
| Prueba unitaria y cobertura | La prueba comprueba un comportamiento acotado con entradas y resultado esperado; cobertura mide cuánto código ejecutaron las pruebas, no si todos los resultados son correctos. El 80 % debe medirse y reportarse, no inferirse de que las pruebas pasen. |
| APK firmado y llave | El APK es el instalador Android; una firma permite verificar quién lo generó y que no fue alterado. La llave privada (`.jks`) se protege y no se publica como secreto en GitHub. |
| `localhost` en emulador | Dentro del emulador, `localhost` apunta al propio emulador, no automáticamente al PC que ejecuta Spring Boot. En Android Emulator se usa `10.0.2.2`; en un teléfono, la IP LAN o una URL HTTPS desplegada. |

### Estado resumido histórico de requisitos (antes del backend)

| Requisito | Estado al 2 de diciembre de 2026 |
| --- | --- |
| App Android y flujo actual de reservas | Implementados sobre Kotlin, Jetpack Compose, Firebase Authentication y Firestore; el código requiere validación funcional en emulador/dispositivo para la defensa. |
| Microservicio propio Spring Boot y base de datos | Pendiente. No existe aún un módulo de backend en el repositorio. SQLite no es obligatorio según las pautas Parcial 4 y 5 revisadas. |
| CRUD desde Android mediante Retrofit | Pendiente. La UI actual accede a Firestore, no a endpoints propios. |
| API externa integrada visualmente | Implementada en el avance 2 con Open-Meteo y Retrofit; endpoint y pruebas JVM verificados. Falta validar la pantalla en el emulador/dispositivo. |
| Pruebas y cobertura mínima del 80 % | Hay pruebas JVM y la suite `testDebugUnitTest` pasa; medir y demostrar el porcentaje requerido está pendiente. |
| APK release firmado | Pendiente. El APK documentado actualmente es de depuración. |
| Evidencia de GitHub, colaboración y Trello | Pendiente de reunir y comprobar; no se puede acreditar solo con una revisión del código local. |

### Avance 2 — Sección de clima con API externa (2 de diciembre de 2026)

- **Funcionalidad añadida:** se incorporó una pantalla accesible desde el inicio del alumno que consulta condiciones actuales referenciales para Santiago (temperatura, sensación térmica, humedad, precipitación, viento y código meteorológico).
- **Integración:** Retrofit ejecuta una solicitud a Open-Meteo y Gson convierte la respuesta JSON a DTO; el repositorio transforma ese DTO al modelo que presenta Compose. Se añadió el permiso `INTERNET`.
- **Experiencia y tolerancia a fallos:** la pantalla representa carga, error y datos recibidos; permite reintentar cuando no hay conexión o la API no responde. La navegación mantiene el botón de regreso.
- **Pruebas añadidas:** validación de conversión DTO→modelo, rechazo de respuestas sin temperatura y traducción de códigos meteorológicos. `testDebugUnitTest` finalizó correctamente; `assembleDebug` generó el APK y la consulta directa al endpoint devolvió los campos y unidades esperados.
- **Validación aún pendiente:** abrir esta pantalla dentro de un emulador/dispositivo con internet y comprobar la experiencia visual y el reintento sin conexión; la consulta HTTPS directa no reemplaza esa prueba de integración Android.
- **Alcance:** esta función acredita consumo visible de una API externa mediante Retrofit; no implementa ni reemplaza el CRUD propio de reservas. Firestore sigue siendo la fuente de las reservas mientras no exista el backend Spring Boot.

#### Conceptos para la defensa

| Concepto | Explicación aplicada al proyecto |
| --- | --- |
| API externa | Servicio de un tercero que aporta datos meteorológicos; Open-Meteo no guarda ni modifica reservas de ReSEM. |
| DTO y JSON | El JSON es el formato recibido por HTTP; el DTO representa sus campos (`temperature_2m`, `weather_code`, etc.) para que Gson los convierta a Kotlin. |
| Retrofit y corrutina | Retrofit genera la llamada HTTP desde una interfaz Kotlin; una función `suspend` permite esperar la respuesta sin bloquear el hilo de interfaz. |
| Estados de UI | El ViewModel publica carga, datos o error; Compose representa cada estado y habilita reintento sin acoplar la pantalla a la petición HTTP. |
| API meteorológica | La consulta solicita unidades y zona horaria explícitas; la ubicación de Santiago es aproximada y la información se presenta como referencial. |

| Requisito | Estado al 2 de diciembre de 2026 |
| --- | --- |
| API externa visible consumida mediante Retrofit | Implementada; pruebas JVM y endpoint verificadas, APK debug compilado. Falta validar la pantalla y conectividad desde la app en un dispositivo/emulador. |
| CRUD Android mediante Retrofit contra microservicio Spring Boot | Sigue pendiente; el flujo de reservas continúa en Firestore. |

### Avance 3 — Alcance claro para el asistente de reservas (2 de diciembre de 2026)

- **Problema observado:** al escribir «dónde queda Melipilla», el asistente devolvía canchas disponibles porque su respuesta por defecto suponía que toda consulta era sobre disponibilidad.
- **Cambio:** se eliminó la barra de texto libre y se conservó el acceso a preguntas frecuentes de disponibilidad, cupos cerca de las 12 y pasos para agendar. La lógica también responde con un mensaje de alcance y sugiere esas preguntas si recibe un texto no reconocido.
- **Pruebas de regresión:** se añadieron casos para «dónde queda Melipilla» (debe orientar a preguntas frecuentes y no listar disponibilidad) y para la pregunta rápida de canchas disponibles (debe seguir mostrando resultados). La primera ejecución del caso de Melipilla falló antes de corregir la lógica; tras el cambio, `testDebugUnitTest` y `assembleDebug` finalizaron correctamente.
- **Conceptos para entender y defender:** el asistente es un sistema basado en reglas, no una IA conversacional; una consulta debe coincidir con una intención o pregunta soportada, y una respuesta de respaldo debe evitar afirmar datos ajenos a la intención. Limitar la UI a preguntas frecuentes hace visible el alcance real y reduce expectativas de búsqueda en lenguaje natural.

### Avance 4 — Navegación del alumno y chats ligados a reservas (2 de diciembre de 2026)

- **Interfaz:** el panel del alumno ahora muestra el título «Inicio» y mantiene una navegación inferior entre Inicio, Reservas y Mensajes. El engranaje permite elegir tema claro, oscuro o el del dispositivo; la preferencia queda guardada localmente.
- **Mensajes:** se retiró del flujo de la app la conversación general que se creaba al entrar a Mensajes. La lista se obtiene de las solicitudes de Firestore; cada fila identifica al alumno/administración y el recinto, y abre la subcolección de mensajes de esa reserva.
- **Regla de disponibilidad del chat:** el alumno propietario y administración pueden abrir/escribir solo en solicitudes `PENDIENTE` o `APROBADA`, cuyo bloque no haya terminado y cuya fecha de inicio esté dentro de los próximos siete días. Las rechazadas, expiradas o fuera de esa ventana no aparecen como chats y el hilo también valida la regla al enviar.
- **Retención:** al abrir Mensajes se borran los mensajes asociados a reservas cuyo bloque terminó hace más de siete días; se conserva el documento de reserva como historial. Este borrado ocurre al consultar la pantalla y depende de los permisos de Firestore; no es una tarea de fondo garantizada si la app no se abre. Para retención automática en servidor se requiere configurar una Cloud Function programada y reglas de seguridad que autoricen la limpieza.
- **Pruebas:** se agregaron pruebas unitarias para solicitudes pendientes/aprobadas, rechazadas, vencidas, fuera de la semana disponible y expiración de mensajes a los siete días. `testDebugUnitTest` y `assembleDebug` finalizaron correctamente tras los cambios; queda pendiente la revisión visual en el emulador y comprobar los permisos reales del proyecto Firebase.

#### Conceptos para entender y defender

| Concepto | Explicación aplicada al proyecto |
| --- | --- |
| Navegación inferior | Menú persistente que cambia entre áreas principales de la app sin mezclar el dashboard con todas las funciones. |
| Preferencias locales | `SharedPreferences` guarda una opción simple del dispositivo, como el tema; no es información compartida ni sincronizada con Firebase. |
| Conversación contextual | El identificador de la reserva determina el hilo, así el alumno y administración hablan sobre una solicitud concreta y no sobre una conversación vacía sin motivo. |
| Autorización por participante | La pantalla compara el rol autenticado y el `usuarioId` de la reserva; la interfaz mejora el flujo, pero las reglas de Firestore deben aplicar la misma restricción en el servidor. |
| Ventana temporal | La lógica revisa estado, fecha y hora del bloque para decidir si el chat está vigente; no basta con que el documento exista. |
| Limpieza diferida y programada | La app puede purgar mensajes cuando alguien abre Mensajes; una eliminación garantizada aunque nadie abra la app necesita una tarea backend programada, por ejemplo una Cloud Function. |

| Requisito | Estado al 2 de diciembre de 2026 |
| --- | --- |
| Inicio, Reservas y Mensajes en el menú del alumno | Implementado con navegación inferior; falta revisión visual en el emulador. |
| Tema claro/oscuro persistente | Implementado con opciones claro, oscuro y sistema usando preferencias locales; falta comprobar visualmente ambos modos. |
| Chat alumno–administración ligado a reserva vigente | Implementado en la app; la autorización real debe reforzarse y probarse en reglas de Firestore. |
| Eliminación automática de mensajes tras una semana | Limpieza diferida al abrir Mensajes; falta configurar una Cloud Function si se requiere borrado en segundo plano independiente del uso de la app. |

### Avance 5 — Tema y configuración desde el inicio de sesión (2 de diciembre de 2026)

- **Problema corregido:** el login estaba dentro del tema global de Compose, pero su contenedor no pintaba explícitamente el fondo; por eso podía verse claro aunque el resto de la app estuviera en oscuro.
- **Cambio:** el fondo de `LoginScreen` ahora usa `MaterialTheme.colorScheme.background`, y se añadió un engranaje en la esquina superior para cambiar entre Claro, Oscuro y Según el dispositivo antes de iniciar sesión.
- **Preferencia:** la selección sigue guardándose en `SharedPreferences` desde `MainActivity`; al cambiarla se recompone el tema global, de modo que el login y las demás pantallas usan la misma apariencia.
- **Verificación pendiente:** compilar y ejecutar las pruebas JVM; falta además revisar visualmente en el emulador las opciones Claro, Oscuro y Sistema.

#### Conceptos para entender y defender

| Concepto | Explicación aplicada al proyecto |
| --- | --- |
| Tema global de Compose | `ResemTheme` publica el esquema Material 3 que consumen las pantallas; los colores semánticos (`background`, `surface`, `onSurface`) hacen que texto y componentes se adapten al modo activo. |
| Fondo transparente | Un `Column` sin color no garantiza que pinte el fondo de la ventana. Aplicar `background(MaterialTheme.colorScheme.background)` evita que el login conserve un área blanca en modo oscuro. |
| Estado y persistencia | `themeMode` actualiza la interfaz en memoria al instante; `SharedPreferences` conserva la opción para el siguiente inicio de la app. La autenticación Firebase permanece independiente de esta preferencia. |

### Avance 6 — Calendario de disponibilidad por recinto (2 de diciembre de 2026)

- **Funcionalidad:** reemplacé el selector de fecha del sistema en `ReservaFormScreen.kt` por un calendario mensual integrado al flujo de reserva, con navegación entre meses y selección de fechas futuras.
- **Disponibilidad real:** el calendario consulta las reservas de Firestore del recinto y mes visibles, en lotes de hasta 30 fechas. Distingue días libres, parcialmente ocupados y sin disponibilidad usando los mismos estados activos, capacidad y reglas de solapamiento que los bloques horarios; las reservas rechazadas no ocupan cupos.
- **Flujo y fallos:** elegir un día mantiene el paso existente de selección de horarios y envío transaccional. Fechas pasadas, recintos cerrados y días sin cupos/horarios no se pueden elegir; durante la carga se muestra progreso, se puede actualizar manualmente y los errores ofrecen reintento sin fingir disponibilidad.
- **Pruebas y compilación:** se añadieron pruebas unitarias para días libres, parciales, completos, reservas rechazadas, recinto en mantención y días sin horarios futuros. `testDebugUnitTest` y `assembleDebug` finalizaron correctamente; el APK debug se genera en `app\build\outputs\apk\debug\app-debug.apk`.
- **Validación pendiente:** revisar el diseño en emulador y confirmar que las reglas reales de Firestore permiten las consultas del mes; si se deniegan, el calendario informa el error y deja reintentar.

#### Conceptos para entender y defender

| Concepto | Explicación aplicada al proyecto |
| --- | --- |
| Calendario mensual | Presenta fechas como una cuadrícula de siete días; cambiar de mes actualiza los datos visibles sin alterar la identidad ni el flujo de la reserva. |
| Disponibilidad agregada | El estado del día resume varios bloques: libre significa sin reservas activas futuras, parcial significa que hay actividad pero queda al menos un bloque con cupos, y no disponible significa que no se puede reservar ese día/recinto. |
| Capacidad y solapamiento | Cada reserva consume un cupo en los intervalos de 30 minutos que atraviesa; las ventanas horarias superpuestas comparten capacidad y una reserva rechazada no cuenta como ocupación. |
| Consulta por lotes (`whereIn`) | Firestore puede buscar las fechas de un mes en grupos de hasta 30 valores; esto evita lanzar una consulta individual por cada día del calendario. |
| Consulta informativa y transacción | El calendario ayuda a elegir, pero la transacción de creación vuelve a validar el cupo en Firestore; así se protege el límite si otra persona reserva al mismo tiempo. |
| Estado de carga y error | Mientras los datos no llegan no se marca ningún día como libre; ante un fallo se ofrece reintento en lugar de presentar disponibilidad falsa. |

### Avance 7 — Backend REST e integración Retrofit (2 de diciembre de 2026)

- **Arquitectura implementada:** se añadió el microservicio Spring Boot en `backend/`, con Cloud Firestore como persistencia de reservas y Firebase Admin SDK para operaciones del servidor. El cliente Android usa `ReservationApi` y `ReservationRepository`; no mantiene una segunda colección local de reservas.
- **Autenticación y roles:** OkHttp obtiene el Firebase ID token del usuario conectado y lo envía como `Authorization: Bearer ...`. El filtro del backend verifica el token y carga el perfil `users/{uid}`. Android ahora resuelve `role` y el alias heredado `rol`, normaliza el valor a mayúsculas y usa `ALUMNO` si ambos faltan.
- **Operaciones REST:** Android usa `GET` para recintos, disponibilidad y reservas; `POST` para crear, `PATCH` para aprobar/rechazar y `DELETE` para cancelar. Las pantallas principales de alumno y administración dejaron de leer/escribir las reservas directamente en Firestore.
- **Disponibilidad:** `GET /api/recintos/{id}/disponibilidad` recibe `desde` y `hasta` (`dd/MM/yyyy`), limita el intervalo a 31 días y devuelve solo el estado/capacidad del recinto y los pares fecha/hora de reservas activas; no expone datos personales. La UI agrega esas ocupaciones para pintar el calendario y seleccionar horario; la creación vuelve a validar disponibilidad en una transacción del backend.
- **Persistencia que sigue en Android:** Firebase Authentication sigue gestionando el inicio de sesión; el chat ligado a reservas y algunas consultas auxiliares aún usan Firestore directamente y no pertenecen al contrato REST de reservas.
- **Pruebas realizadas en esta actualización:** las suites JVM de Android y backend se ejecutaron con `--rerun-tasks`, y `assembleDebug` compiló la app. Las pruebas unitarias de DTO/roles no sustituyen una prueba de integración conectada a Firestore.
- **Emulador local preparado:** `firebase.json` configura Auth y Firestore en los puertos `9099` y `8080`, con el proyecto `demo-reservaem`; `.firebaserc` selecciona ese ID y `firestore.rules` deniega accesos de clientes. El perfil Spring `emulator` evita ADC/credenciales de nube y exige ambas variables de emulador.
- **Verificación del entorno:** `.\gradlew.bat -p backend test` pasó (4 pruebas). Firebase CLI no estaba disponible y su preparación no concluyó; por ello no se inició el emulador ni se ejecutó el CRUD.
- **Pendientes:** ejecutar crear/listar/aprobar/rechazar/cancelar contra Firestore Emulator; revisar interfaz y API externa en dispositivo; medir la cobertura global del 80 %; configurar un APK `release` firmado y desplegar backend HTTPS.

#### Conceptos para explicar

| Concepto | Aplicación en ReSEM |
| --- | --- |
| Fuente de verdad | Las reservas se guardan en Firestore y el microservicio Spring Boot es la vía de acceso para los flujos principales de Android. |
| Token Bearer | Credencial de Firebase Authentication enviada en la cabecera HTTP; el servidor valida su firma y obtiene el UID, no confía en un UID escrito por el cliente. |
| Separación autenticación/autorización | Authentication identifica a la persona; el documento de perfil determina el rol y el servicio limita cada acción según propietario o `ADMIN`. |
| Disponibilidad anonimizada | El calendario solo necesita ocupaciones por fecha/hora y capacidad; el endpoint evita revelar nombre, correo e identidad de quienes reservaron. |
| Validación de concurrencia | La disponibilidad de pantalla es informativa; al crear, el backend repite la comprobación en transacción para evitar sobreasignar el último cupo. |

| Requisito | Estado vigente al cierre de este avance |
| --- | --- |
| Microservicio Spring Boot y Firestore | Implementados; falta validar con credenciales y Firestore Emulator/proyecto de prueba. |
| CRUD Android por Retrofit | Implementado en los flujos principales; falta probar operaciones conectadas en un entorno Firebase de prueba. |
| Interfaz Material 3, formularios, navegación y estado | Implementados; falta verificación visual y recorrido funcional en emulador/dispositivo. |
| Almacenamiento local | Solo se guardan preferencias del tema; las reservas no están disponibles offline. |
| API externa Open-Meteo | Implementada con Retrofit y pruebas JVM; falta validación visual en dispositivo. |
| Documentación técnica | README raíz, ficha y guía del backend describen arquitectura/contrato; falta agregar evidencia real del CRUD y despliegue. |
| Roles `role`/`rol` entre app y backend | Normalización compartida en comportamiento y pruebas unitarias Android. |
| Cobertura mínima del 80 % | Pendiente medir y demostrar. |
| APK `release` firmado y backend HTTPS | Pendientes; no se encontró APK `release` ni configuración de firma. |