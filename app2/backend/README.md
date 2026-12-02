# Backend ReSEM

Microservicio REST Spring Boot que autentica usuarios con Firebase Authentication y persiste reservas en la misma base Cloud Firestore que usa la aplicación Android. El backend usa Firebase Admin SDK: sus operaciones de servidor **no están restringidas por las reglas cliente de Firestore**, por eso valida tokens, propietario y rol antes de atender cada endpoint.

## Requisitos y configuración local

- JDK 17 o superior.
- Para el entorno local: Node.js/npm para Firebase Emulator; no se necesita proyecto de nube ni cuenta de servicio.
- Para conectar Firebase real: proyecto con Authentication y Cloud Firestore, más credenciales de servidor con permisos mínimos. En producción, prefiere Application Default Credentials/Workload Identity en lugar de una llave descargable.

Para probar el CRUD localmente no necesitas una cuenta de servicio: usa el procedimiento de [Firestore Emulator](#prueba-local-con-firebase-emulator). Para conectarte a un proyecto Firebase real, crea una cuenta de servicio en Google Cloud con permisos mínimos para Firestore, guarda el JSON fuera del repositorio y configura las variables:

   ```powershell
   $env:FIREBASE_PROJECT_ID = "id-real-del-proyecto"
   $env:GOOGLE_APPLICATION_CREDENTIALS = "C:\ruta-segura\firebase-service-account.json"
   ```

Ejecuta las pruebas y el servidor:

   ```powershell
   .\gradlew.bat -p backend test
   .\gradlew.bat -p backend bootRun
   ```

   El servicio escucha en `http://localhost:8080` (o en el puerto indicado por `PORT`). `GET /api/health` es público y solo confirma que el proceso responde. La documentación interactiva está en `http://localhost:8080/swagger-ui.html` y OpenAPI en `http://localhost:8080/v3/api-docs`.

Para probar desde Android Emulator, el host de la computadora normalmente es `http://10.0.2.2:8080`; en un dispositivo físico se usa la IP LAN del equipo. No publiques un servicio con HTTP ni uses datos reales fuera de un entorno seguro.

## Autenticación y autorización

Todas las rutas salvo `/api/health` requieren `Authorization: Bearer <Firebase ID token>`. Obtén un ID token con Firebase Authentication en el cliente y, en Swagger, usa el botón **Authorize** y pega el token sin las comillas. El servidor valida firma, audiencia, expiración y revocación del token y consulta `users/{uid}` para obtener `role` (también reconoce `rol`); solo admite `ADMIN` y `ALUMNO`.

- Alumnos solo listan y consultan sus propias reservas; al crear, el `usuarioId`, nombre y correo provienen del perfil autenticado, no del cuerpo JSON.
- Administración puede listar todas las reservas y cambiar estado de solicitudes pendientes.
- Solo el propietario puede cancelar sus solicitudes activas.
- El backend Admin SDK omite las reglas Firestore. Mantén restringida la cuenta de servicio, protege los campos de rol en reglas Firebase y no permitas acceso administrativo desde el cliente.

## Endpoints

| Método | Ruta | Acceso y resultado |
| --- | --- | --- |
| `GET` | `/api/health` | Público; estado del proceso. |
| `GET` | `/api/recintos` | Usuario autenticado; lista recintos. |
| `GET` | `/api/recintos/{id}` | Usuario autenticado; detalle del recinto. |
| `GET` | `/api/recintos/{id}/disponibilidad?desde=dd/MM/yyyy&hasta=dd/MM/yyyy` | Usuario autenticado; ocupaciones activas anonimizadas en un rango de hasta 31 días. |
| `GET` | `/api/reservas` | Alumno: propias; `ADMIN`: todas, ordenadas por fecha de creación. |
| `GET` | `/api/reservas/{id}` | Propietario o `ADMIN`. |
| `POST` | `/api/reservas` | Crea una solicitud `PENDIENTE` y ocupa cupos mediante transacción. |
| `PATCH` | `/api/reservas/{id}/estado` | Solo `ADMIN`; permite `APROBADA` o `RECHAZADA`; rechazar libera cupos. |
| `DELETE` | `/api/reservas/{id}` | Propietario; elimina reservas `PENDIENTE` o `APROBADA` y libera cupos. |

Crear una reserva:

```json
{
  "recintoId": "3",
  "fecha": "08/12/2026",
  "hora": "8:00 - 9:00"
}
```

Cambiar estado como administrador:

```json
{
  "estado": "APROBADA"
}
```

La respuesta mantiene los nombres de campos existentes en Android (`usuarioId`, `recintoId`, `recintoNombre`, `fecha`, `hora`, `estado`, `timestamp`, `cupos`, `slotKeys`). El backend valida que la reserva sea futura y que el horario corresponda a los bloques de una hora de la aplicación; comprueba el recinto, cupos disponibles y solicitudes pendientes superpuestas dentro de una transacción. La ruta de disponibilidad devuelve únicamente el estado/capacidad del recinto y los pares `fecha`/`hora` de las reservas activas; no revela propietarios, nombres ni correos.

## Prueba local con Firebase Emulator

La configuración del repositorio levanta Firestore en `127.0.0.1:8080` y Authentication en `127.0.0.1:9099`, usando el proyecto aislado `demo-reservaem`. Este ID `demo-` evita acceder por accidente a un proyecto real. Las reglas locales deniegan accesos directos de clientes; el backend usa Admin SDK y las omite, por lo que las pruebas deben llamar a la API.

Requisitos: Node.js/npm y JDK 17 o superior. Desde la raíz del repositorio, inicia los emuladores (Firebase CLI se descarga temporalmente con `npx` si no está instalada):

```powershell
npx --yes firebase-tools emulators:start --only auth,firestore --project demo-reservaem
```

En otra ventana PowerShell, desde la raíz, inicia el backend apuntando solo a ambos emuladores. El perfil falla al iniciar si falta cualquiera de las variables de emulador y usa credenciales locales ficticias, nunca ADC ni una llave de servicio:

```powershell
$env:SPRING_PROFILES_ACTIVE = "emulator"
$env:FIREBASE_PROJECT_ID = "demo-reservaem"
$env:FIRESTORE_EMULATOR_HOST = "127.0.0.1:8080"
$env:FIREBASE_AUTH_EMULATOR_HOST = "127.0.0.1:9099"
.\gradlew.bat -p backend bootRun
```

Para obtener un token de usuario de prueba, crea la cuenta directamente en Auth Emulator. No uses cuentas ni contraseñas reales:

```powershell
$student = Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=fake-api-key" -ContentType "application/json" -Body '{"email":"alumno@example.test","password":"prueba123456","returnSecureToken":true}'
$admin = Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=fake-api-key" -ContentType "application/json" -Body '{"email":"admin@example.test","password":"prueba123456","returnSecureToken":true}'
```

Registra sus perfiles y un recinto en Firestore Emulator (los documentos se escriben directamente en el emulador, no en la nube):

```powershell
$documents = "http://127.0.0.1:8080/v1/projects/demo-reservaem/databases/(default)/documents"
Invoke-RestMethod -Method Patch -Uri "$documents/users/$($student.localId)" -ContentType "application/json" -Body (@{ fields = @{ role = @{ stringValue = "ALUMNO" }; nombre = @{ stringValue = "Alumno de prueba" }; correo = @{ stringValue = $student.email } } } | ConvertTo-Json -Depth 8)
Invoke-RestMethod -Method Patch -Uri "$documents/users/$($admin.localId)" -ContentType "application/json" -Body (@{ fields = @{ role = @{ stringValue = "ADMIN" }; nombre = @{ stringValue = "Admin de prueba" }; correo = @{ stringValue = $admin.email } } } | ConvertTo-Json -Depth 8)
Invoke-RestMethod -Method Patch -Uri "$documents/recintos/emulator" -ContentType "application/json" -Body '{"fields":{"nombre":{"stringValue":"Recinto Emulator"},"estado":{"stringValue":"DISPONIBLE"},"cuposTotales":{"integerValue":"2"}}}'
```

Con `$student.idToken` prueba listar y crear (usa una fecha futura y un bloque disponible):

```powershell
$headers = @{ Authorization = "Bearer $($student.idToken)" }
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/reservas" -Headers $headers
$fecha = (Get-Date).AddDays(2).ToString("dd/MM/yyyy")
$reservation = Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:8080/api/reservas" -Headers $headers -ContentType "application/json" -Body (@{ recintoId = "emulator"; fecha = $fecha; hora = "8:00 - 9:00" } | ConvertTo-Json)
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/reservas/$($reservation.id)" -Headers $headers
```

Para probar actualización administrativa y eliminación, usa el token del admin para aprobar y luego el token del propietario para cancelar:

```powershell
$adminHeaders = @{ Authorization = "Bearer $($admin.idToken)" }
Invoke-RestMethod -Method Patch -Uri "http://127.0.0.1:8080/api/reservas/$($reservation.id)/estado" -Headers $adminHeaders -ContentType "application/json" -Body '{"estado":"APROBADA"}'
Invoke-RestMethod -Method Delete -Uri "http://127.0.0.1:8080/api/reservas/$($reservation.id)" -Headers $headers
```

El ejemplo calcula una fecha futura automáticamente. Detén los emuladores con `Ctrl+C`; sus datos temporales se pierden al detenerlos salvo que se configure exportación.

## Colecciones Firestore

El servicio trabaja con `users/{uid}`, `recintos/{recintoId}`, `reservas/{id}` y `cupos_horarios/{recintoId_fecha_inicio}`. Para documentos de reserva heredados sin `slotKeys`, genera los segmentos desde `recintoId`, `fecha` y `hora` al cancelar/rechazar. La autenticación de chat y los mensajes (`reservas/{id}/mensajes`) no se exponen en este API.

## Estado de integración

La app Android consume con Retrofit las rutas de recintos, disponibilidad y reservas. Firebase sigue proporcionando autenticación; los chats y el asistente conservan algunas lecturas directas de Firestore. Las pruebas unitarias no sustituyen la prueba integrada de operaciones/transacciones con Firestore Emulator o un proyecto Firebase de pruebas.