# Backend REST de demostración

Microservicio Spring Boot para probar el contrato REST de reservas con H2 local. Está limitado a `127.0.0.1:8080`; no está autenticado ni preparado para exposición pública.

## Requisitos y ejecución en Windows

Se requiere JDK 17. El proyecto configura el toolchain de Gradle para Java 17; si no está instalado, Gradle puede intentar descargarlo mediante Foojay. Si Windows o la red institucional bloquea esa descarga, instala JDK 17 desde un origen aprobado y vuelve a ejecutar los comandos:

```powershell
.\gradlew.bat -p backend test
.\gradlew.bat -p backend bootRun
```

Desde la raíz del proyecto Android también puedes ejecutar las tareas `:backend:test` y `:backend:bootRun`.

No se necesitan permisos de administrador ni abrir una regla de entrada del firewall para la prueba desde el mismo computador. Comprueba el servicio en otra ventana de PowerShell:

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
```

## Endpoints

| Método | Ruta | Uso |
| --- | --- | --- |
| `GET` | `/api/v1/health` | Estado del servicio. |
| `GET` | `/api/v1/reservas?usuarioId={uid}` | Lista todas o filtra por usuario. |
| `GET` | `/api/v1/reservas/{id}` | Consulta una reserva. |
| `POST` | `/api/v1/reservas` | Crea una reserva en estado `PENDIENTE`. |
| `PUT` | `/api/v1/reservas/{id}/estado` | Cambia a `PENDIENTE`, `APROBADA` o `RECHAZADA`. |
| `DELETE` | `/api/v1/reservas/{id}` | Elimina una reserva. |

La aplicación Android puede construir el cliente Retrofit con `-PreservasApiBaseUrl=http://10.0.2.2:8080/` para un emulador Android Studio. La URL queda vacía por defecto: el cliente no se crea ni hace solicitudes hasta configurarla. La variante `debug` permite HTTP para esta prueba local; una compilación `release` no tiene esa excepción.

## Límites importantes

- H2 guarda datos locales en `backend/data/`; no comparte ni sincroniza reservas entre equipos.
- Las pantallas Android todavía usan Firestore. Este CRUD no debe activarse parcialmente ni usarse junto con Firestore para guardar la misma reserva.
- El backend aún no verifica tokens de Firebase, roles, permisos ni disponibilidad/cupos; tampoco reemplaza las transacciones de Firestore actuales.
- No cambies `server.address` a `0.0.0.0` ni abras puertos para evitar controles de Windows. Para una evaluación desde otros computadores se necesita un despliegue autorizado con HTTPS, autenticación y base de datos compartida.