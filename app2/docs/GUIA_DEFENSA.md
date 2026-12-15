# Preparación para defensa individual (15 minutos)

Esta guía apoya el estudio previo. Durante la evaluación, explica con tus palabras y demuestra el proyecto sin depender de IA ni de esta documentación.

Confirmaste que las pautas EFT DSY1105 de 2025 en `Temario` aplican a la evaluación. ReSEM implementa cuatro roles, recuperación, perfil y recursos nativos; el usuario confirmó el perfil/foto opcional y las pantallas revisadas de Encargado/ADMIN. La corrida del 15/12 registra 82 pruebas Android JVM, 39 backend y 4 instrumentadas aprobadas; `:androidLogicCoverage` mide 19 clases `ViewModel`/`Repository` con 98,44 % de líneas y 91,14 % de ramas. La cobertura agregada Android JVM+backend es 29,7 %/28,3 % (líneas/ramas), por debajo del 80 %. SMTP real y APK release siguen bloqueados/pendientes; la llave `.jks` comprometida no debe reutilizarse ni subirse públicamente.

## Propuesta de distribución del tiempo

| Minutos | Demostración |
|---|---|
| 0–2 | Problema abordado y cuatro roles: `ALUMNO`, `ADMIN`, `ENCARGADO_RECINTO`, `SUPERVISOR`. |
| 2–4 | Arquitectura Android → API REST → Spring Boot → SQLite; identifica límites de MVVM parcial. |
| 4–7 | Registro/login, JWT, BCrypt y control de roles en backend. |
| 7–10 | Solicitud de reserva, validación de cupos y aprobación/rechazo. |
| 10–12 | Chat y actualización mediante consultas/sondeo; diferencia respecto de tiempo real. |
| 12–14 | Pruebas, reportes de cobertura y Docker/volumen. |
| 14–15 | Pendientes verificables, riesgos y cierre. |

## Conceptos, aplicación y preguntas

| Concepto | Qué significa y cómo se aplica | Archivos para localizar / demostración | Pregunta posible y respuesta breve |
|---|---|---|---|
| Kotlin y Jetpack Compose | Kotlin es el lenguaje Android; Compose describe la UI mediante funciones composables que reaccionan al estado. ReSEM usa pantallas Compose y componentes Material. | `app/src/main/java/.../ui/screens`; abrir login o reservas. | ¿Por qué Compose? Permite construir UI declarativa y conectar estado con renderizado. |
| MVVM | View separa presentación, ViewModel conserva estado/lógica de pantalla; Repository abstrae acceso a datos. La separación existe parcialmente: algunas pantallas llaman APIs directamente. | `ui/viewmodel/AuthViewModel.kt`, `data/ReservationRepository.kt`, pantallas de administración. | ¿Todo ReSEM es MVVM estricto? No; se ha identificado acceso directo desde algunas pantallas y no se afirma una separación completa. |
| Retrofit y OkHttp | Retrofit convierte interfaces anotadas en llamadas HTTP; OkHttp ejecuta la conexión y añade autenticación a la API propia. Gson transforma JSON/DTO. | `data/reservations/ReservationsApi.kt`, `data/network/ApiHttpClient.kt`, `ApiClientFactory.kt`. | ¿Dónde va el JWT? En el interceptor de la API propia, no en la petición pública de Open-Meteo. |
| REST y CRUD | Recursos se manipulan con métodos HTTP: GET consulta, POST crea, PUT actualiza, DELETE elimina. | `backend/.../reservations/ReservaController.java`; ejecutar health y explicar los endpoints. | ¿La UI decide si hay cupo? No; solo presenta disponibilidad, el backend valida definitivamente. |
| Spring Boot, capas y DTO | Controller adapta HTTP; Service aplica reglas; Repository persiste; DTO limita los datos de entrada/salida. | Paquetes `backend/.../auth`, `reservations`, `recintos`, `chat`; mostrar `ReservaRequest` y `ReservaResponse`. | ¿Por qué DTO y entidad separados? Para no exponer directamente el modelo de persistencia ni aceptar campos que el cliente no debe controlar. |
| JWT y BCrypt | JWT firmado identifica usuario/rol y expira; BCrypt almacena hashes de contraseñas, no la contraseña en texto. | `JwtService.java`, `JwtAuthenticationFilter.java`, `SecurityConfig.java`, `AuthService.java`. | ¿Puede el cliente asignarse ADMIN? No; el registro asigna `ALUMNO` en el servidor. |
| Permisos de los cuatro roles | El servidor aplica políticas distintas: alumno reserva; admin gestiona; encargado modifica solo recintos asignados; supervisor consulta reservas sin mutar. | `RecintoController.java`, `RecintoService.java`, `ReservaController.java`, `RoleAuthorizationTest.java`; demostrar 403 desde API para acciones no permitidas. | ¿Por qué no confiar en ocultar botones? Porque el cliente no es una frontera de seguridad; cada permiso se verifica en el backend. |
| Perfil y galería | El usuario cambia solo su nombre; foto del selector Android se guarda en archivo privado local con límite de tamaño, sin subirla. | `ProfileScreen.kt`, `AuthViewModel.kt`, `AuthController.java`, `ActualizarPerfilRequest.java`; el usuario confirmó perfil y picker en el AVD, sin captura archivada. | ¿La foto se sincroniza? No, es local por dispositivo/cuenta; el servidor solo guarda datos del perfil definidos en el contrato. |
| Recuperación por correo | Un token aleatorio se guarda como hash, expira y solo funciona una vez; el envío requiere SMTP configurado. | `PasswordResetService.java`, `PasswordResetTokenEntity.java`, `PasswordResetFlowTest.java`, `ResetPasswordScreen.kt`; test usa SMTP simulado. | ¿Qué pasa si el email no existe? La API devuelve la misma respuesta genérica; no revela si la cuenta está registrada. |
| SQLite | Base relacional embebida usada por el backend para guardar usuarios, recintos, reservas y mensajes. | `application.properties`, `docker-compose.yml`, entidades JPA. | ¿Es Firebase la fuente vigente? No; la API Spring Boot/SQLite es la fuente de verdad actual. |
| Docker y volumen | Imagen empaqueta el backend; contenedor lo ejecuta; volumen nombrado persiste `/data/resem.db` más allá del ciclo del contenedor. | `backend/Dockerfile`, `docker-compose.yml`; mostrar configuración/health si Docker funciona. | ¿Qué pasa si elimino el volumen? Se pierden los datos; no se debe usar `down -v` sin autorización/respaldo. |
| Transacciones y concurrencia | La operación de reserva valida disponibilidad y guarda en transacción; un lock por recinto/fecha coordina las llamadas dentro de una JVM. | `ReservaService.java`, `SQLiteConcurrentReservationsTest.java`. | ¿La prueba garantiza varias instancias? No; cubre una instancia/JVM, archivo SQLite y pool de una conexión. |
| Pruebas y cobertura | JUnit/MockMvc comprueba casos y reglas; JaCoCo/Kover cuentan líneas/ramas ejecutadas. Cobertura no equivale por sí sola a calidad. | `app/src/test`, `app/src/androidTest`, `backend/src/test`, `docs/REPORTE_PRUEBAS.md`; reproducir con `:androidLogicCoverage`. | ¿Se acredita el 80 % de la EFT? Sí para el scope explícito Android `ViewModel`/`Repository`: 98,44 % líneas y 91,14 % ramas; no para el agregado global Android/backend. |
| Firma APK | La firma verifica el origen/integridad del APK; una llave de distribución debe protegerse y conservarse para actualizar la misma app. | `app/build.gradle.kts`; build release pendiente de una llave no comprometida y credenciales locales. | ¿Se probó release firmado? No. El APK release firmado/verificado/instalado sigue pendiente. |
| Servicio externo | Open-Meteo se consulta por HTTPS en un cliente sin JWT; los errores/red afectan la disponibilidad del dato. | `data/weather/WeatherApi.kt`, `WeatherRepository.kt`, pantalla de clima. | ¿Está validada la pantalla Android? Aún no en la evidencia documentada; la petición desde el PC no basta. |

## Guía de conceptos: definición, propósito, ejemplo y código

| Concepto | Definición y propósito en ReSEM | Ejemplo sencillo | Ubicación real |
|---|---|---|---|
| POO | Organiza comportamiento y datos en clases; encapsula responsabilidades. | `ReservaService` aplica las reglas de una operación de reserva. | `backend/.../reservations/ReservaService.java` |
| Kotlin | Lenguaje principal del cliente Android; sus tipos y corrutinas permiten escribir lógica Android concisa. | `suspend fun` llama al API sin bloquear la UI. | `app/src/main/java/com/sebatrejo/resem` |
| Jetpack Compose | UI declarativa que vuelve a dibujar componentes según estado. | Una pantalla muestra progreso mientras carga reservas. | `app/src/main/java/com/sebatrejo/resem/ui/screens` |
| MVVM | Separa vista, estado/lógica de presentación y acceso a datos; en ReSEM es parcial. | `AuthViewModel` ejecuta login y publica su resultado a Compose. | `ui/viewmodel/AuthViewModel.kt`, `data/auth/AuthRepository.kt` |
| Repository Android | Abstrae acceso HTTP para ViewModels/pantallas. | `AuthRepository` delega login y perfil en la API Retrofit. | `data/auth/AuthRepository.kt`, `data/ReservationRepository.kt` |
| DTO | Objeto de transporte que limita campos que entran/salen por HTTP. | `LoginRequest` contiene correo y password, no el rol que se asignará. | `backend/.../auth`, `data/auth/AuthApi.kt` |
| JSON | Texto estructurado usado en solicitudes/respuestas REST. | Login envía `{"correo":"...","password":"..."}`. | `AuthApi.kt`, DTO `backend/.../auth` |
| Retrofit | Convierte interfaces anotadas en llamadas HTTP. | `AuthApi.login()` ejecuta `POST /api/v1/auth/login`. | `data/auth/AuthApi.kt`, `data/network/ApiClientFactory.kt` |
| OkHttp | Ejecuta transporte HTTP, timeouts e interceptor Bearer. | Añade `Authorization: Bearer ...` a la API propia. | `data/network/ApiHttpClient.kt` |
| API REST | Recursos accesibles mediante HTTP y contratos de respuesta/código. | `GET /api/v1/health` verifica que el backend responda. | `AuthController.java`, `ReservaController.java` |
| CRUD | Crear, consultar, actualizar y eliminar recursos. | Crear reserva con POST, consultarla con GET y resolver estado con PUT. | `reservations/ReservaController.java` |
| Spring Boot | Framework Java que arranca el backend y compone sus servicios. | Inicia los controladores y configura JPA/seguridad. | `backend/src/main/java/.../BackendApplication.java` |
| Controller | Adapta ruta HTTP, autenticación/validación y respuesta al service. | `ReservaController` recibe y responde una reserva. | `backend/.../reservations/ReservaController.java` |
| Service | Aplica reglas de negocio y autorización de una operación. | Rechaza una reserva si ya no hay cupo. | `backend/.../reservations/ReservaService.java` |
| Repository backend | Abstrae consultas/persistencia del ORM. | Buscar una reserva o usuario por su identificador. | Interfaces `*Repository.java` en `backend/...` |
| SQLite | Base relacional persistente del backend local. | Tras reiniciar el contenedor, el volumen conserva usuarios y reservas. | `backend/src/main/resources/application.properties`, `docker-compose.yml` |
| Docker | Empaqueta/ejecuta servicio; volumen conserva `/data`. | Compose inicia `backend` y monta `resem-data`. | `backend/Dockerfile`, `docker-compose.yml` |
| JWT | Token firmado que identifica la sesión y vence; el cliente lo presenta en rutas privadas. | Login entrega token; `/auth/me` lo valida. | `JwtService.java`, `JwtAuthenticationFilter.java` |
| BCrypt | Hash de contraseña con verificación resistente; no es cifrado reversible. | `matches()` compara clave ingresada y hash persistido. | `SecurityConfig.java`, `AuthService.java` |
| Transacción | Agrupa lecturas/escrituras para mantener consistencia. | Reservar requiere comprobar cupos y guardar sin sobrepasar capacidad. | `ReservaService.java`, transacciones Spring/JPA |
| Concurrencia | Solicitudes simultáneas compiten por un recurso compartido. | Dos peticiones intentan tomar el último cupo; solo una se acepta en la prueba de una JVM. | `SQLiteConcurrentReservationsTest.java` |
| Corrutinas | Permiten suspender trabajo de red sin bloquear el hilo UI. | Llamar un método Retrofit `suspend` desde un `ViewModel`. | `AuthViewModel.kt`, `WeatherViewModel.kt`, `kotlinx-coroutines` |
| Prueba unitaria | Prueba una unidad/lógica aislada en JVM. | Probar que una fecha pasada se rechaza. | `app/src/test`, `backend/src/test` |
| Prueba instrumentada | Ejecuta la app/tests en Android real o emulador. | `LoginScreenTest` verifica validación y tema en el AVD. | `app/src/androidTest/.../LoginScreenTest.kt` |
| Cobertura | Cuenta líneas/ramas ejecutadas por tests; no prueba ausencia de defectos. | Comparar `ViewModel`/`Repository` scope con el agregado Android+backend. | `docs/REPORTE_PRUEBAS.md`, `:androidLogicCoverage` |
| APK firmado | Paquete Android cuyo certificado verifica origen/integridad; una llave release debe protegerse. | Debug está firmado con clave de depuración; release requiere llave nueva y firma comprobada. | `app/build.gradle.kts`, `app/build/outputs/apk/debug` |

La tabla de arriba aporta una explicación oral y preguntas; esta referencia añade una definición, propósito, ejemplo y ruta de código para estudiar cada concepto. No se debe mostrar ni entregar la llave privada durante la defensa.

## Ejercicios de práctica antes de la evaluación

No están implementados por esta guía; practicar en una rama local y guardar el cambio. Cada ejercicio recorre presentación, contrato REST y persistencia:

### Ejercicio 1 — Guardar observación de reserva (básico)

- **Objetivo:** agregar un campo opcional de observación y mostrarlo en la ficha de reserva.
- **Archivos a localizar:** `app/src/main/java/com/sebatrejo/resem/ui/screens/ReservaFormScreen.kt`, `data/reservations/ReservationsApi.kt`, `backend/.../reservations/ReservaRequest.java`, `ReservaEntity.java`, `ReservaResponse.java`, `ReservaService.java`.
- **Cambios:** agregar entrada y DTO Android; validar y persistir en backend; incluir en respuesta/UI. Definir explícitamente límite/tamaño y compatibilidad con registros anteriores antes de codificar.
- **Pruebas:** ampliar `backend/src/test/.../reservations/ReservaControllerTest.java`; añadir test de mapeo/UI apropiado; ejecutar `:backend:test` y `:app:testDebugUnitTest`.
- **Resultado esperado:** observación visible al recargar la reserva y registros existentes compatibles.

### Ejercicio 2 — Cancelación con estado (intermedio)

- **Objetivo:** convertir cancelación física en transición auditable `CANCELADA`, conservando historial y liberando cupos.
- **Archivos a localizar:** `ReservaService.java`, `ReservaRepository.java`, `ReservaEntity.java`, `ReservaResponse.java`, `RecintoService.java`, endpoint DELETE/PUT de `ReservaController.java`, `MisReservasScreen.kt` y DTO Android.
- **Cambios:** acordar estados válidos/transiciones, modificar reglas de disponibilidad, autorización, chat y presentación. No cambiar una parte sin revisar todas las consultas de estados activos.
- **Pruebas:** cubrir cancelar propia/ajena, estado terminal, cupos liberados, historial visible y chat cerrado; ejecutar suites Android y backend.
- **Resultado esperado:** al cancelar se conserva registro y auditoría, no consume cupo y no habilita acciones posteriores indebidas.

### Ejercicio 3 — Configurar capacidad por recinto (avanzado)

- **Objetivo:** administrar desde la app un cambio de capacidad y reflejarlo en disponibilidad persistida/calculada.
- **Archivos a localizar:** `RecintoEntity.java`, `RecintoController.java`, `RecintoService.java`, `RecintoResponse.java`, `RecintoRepository.java`, `ReservationsApi.kt`, pantalla de estado/administración y pruebas de reservas.
- **Cambios:** diseñar DTO/validación y permiso `ADMIN`; conservar la capacidad en SQLite y definir qué ocurre si la nueva capacidad es menor que reservas activas.
- **Pruebas:** permiso alumno rechazado, capacidad inválida, reducción bajo ocupación, disponibilidad posterior y creación concurrente; compilar Android/backend y probar flujo desde ambos roles.
- **Resultado esperado:** el cambio autorizado persiste tras reinicio y nunca permite sobreasignar el nuevo límite.
