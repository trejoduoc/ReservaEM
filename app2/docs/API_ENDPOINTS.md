# Contratos REST actuales

Contrato resumido a partir de los controladores y DTO actuales. Base de host para el servicio local: `http://127.0.0.1:8080/`. En el emulador Android Studio se verificó la app con `http://10.0.2.2:8080/`, que es el valor debug predeterminado de `BuildConfig.RESERVAS_API_BASE_URL`. Los recursos privados requieren `Authorization: Bearer <JWT>`.

La respuesta exacta de errores puede variar por endpoint; no se asume un formato JSON uniforme para todos los errores. La disponibilidad recibe parámetros `fecha` repetibles. Las fechas aceptan ISO (`yyyy-MM-dd`) o `dd/MM/yyyy`; la disponibilidad normaliza internamente a `dd/MM/yyyy`.

## Salud y autenticación

| Método y ruta | Acceso | Respuesta / comportamiento |
|---|---|---|
| `GET /api/v1/health` | Público | `200`, `{"status":"UP"}`. |
| `POST /api/v1/auth/register` | Público | `201`; registra `ALUMNO` y entrega `token` y `usuario`; no acepta rol del cliente. |
| `POST /api/v1/auth/login` | Público | `200`; correo o alias más contraseña; credenciales inválidas producen `401`. |
| `GET /api/v1/auth/me` | Autenticado | Devuelve el perfil de la sesión. |
| `PUT /api/v1/auth/me` | Autenticado | Actualiza solo el nombre propio; no cambia correo ni rol. |
| `POST /api/v1/auth/forgot-password` | Público | `202`; respuesta genérica para evitar enumeración; envía correo solo si SMTP está habilitado. |
| `POST /api/v1/auth/reset-password` | Público | `204`; requiere token válido, sin usar y no expirado; cambia la clave e invalida sesiones anteriores. |

Registro recibe `nombre`, `correo` y `password`; login recibe `correo` (o alias) y `password`. `AuthResponse` contiene `token` y `usuario` con `id`, `nombre`, `correo` y `rol`. Los enlaces usan `resem://password-reset?token=...`; el token expira a los 15 minutos por defecto. El correo real requiere SMTP externo y configuración local.

## Recintos y disponibilidad

| Método y ruta | Acceso | Comportamiento |
|---|---|---|
| `GET /api/v1/recintos` | JWT | `ADMIN`, `ALUMNO`, `SUPERVISOR`: todos; encargado: solo asignados. |
| `GET /api/v1/recintos/{id}/disponibilidad?fecha=dd/MM/yyyy` | JWT | Una o más fechas; devuelve fecha, estado, capacidad y cupos por bloque; encargado restringido a asignaciones propias. |
| `GET /api/v1/recintos/encargados` | `ADMIN` | Lista usuarios con rol encargado. |
| `PUT /api/v1/recintos/{id}/encargado` | `ADMIN` | Cuerpo `{"usuarioId":"..."}`; el usuario debe ser `ENCARGADO_RECINTO`. |
| `PUT /api/v1/recintos/{id}/estado` | `ADMIN` o encargado asignado | Recibe `DISPONIBLE`, `MANTENCION` o `NO_DISPONIBLE`; backend verifica asignación. |

Los bloques empiezan cada 30 minutos entre las 08:00 y las 19:00, duran una hora y terminan como máximo a las 20:00. Estados de disponibilidad incluyen `DISPONIBLE`, `PARCIAL`, `COMPLETO`, `CERRADO` y `SIN_HORARIOS`.

## Reservas

| Método y ruta | Acceso | Comportamiento |
|---|---|---|
| `GET /api/v1/reservas` | JWT | `ALUMNO`: propias; `ADMIN`/`SUPERVISOR`: todas; encargado no obtiene reservas globales. |
| `GET /api/v1/reservas/{id}` | JWT | Propietario, `ADMIN` o `SUPERVISOR`; alumno ajeno es denegado. |
| `POST /api/v1/reservas` | `ALUMNO` | Crea `PENDIENTE`; `201`. Ejemplo: `{"recintoId":"1","fecha":"15/12/2026","hora":"19:00 - 20:00"}`. |
| `PUT /api/v1/reservas/{id}/estado` | `ADMIN` | Recibe `APROBADA` o `RECHAZADA`; resuelve una solicitud pendiente. |
| `DELETE /api/v1/reservas/{id}` | Propietario o `ADMIN` | Elimina la reserva autorizada; `204`. |

`ReservaResponse` expone `id`, usuario, recinto, fecha, hora, estado y timestamp. El backend verifica fecha futura, intervalos, capacidad, solapamiento, duplicidad, propiedad y transición. Según la operación se usan `400`, `401`, `403`, `404` o `409`; aprobación vencida devuelve conflicto.

## Mensajes

| Método y ruta | Acceso | Comportamiento |
|---|---|---|
| `GET /api/v1/mensajes/conversaciones` | JWT | Alumno: propias; administración: conversaciones autorizadas. |
| `GET /api/v1/reservas/{id}/mensajes` | Solicitante o `ADMIN` | Lista mensajes si el chat está vigente. |
| `POST /api/v1/reservas/{id}/mensajes` | Solicitante o `ADMIN` | Cuerpo `{"body":"..."}`; hasta 2.000 caracteres; `201`. |

El chat opera en reservas `PENDIENTE` o `APROBADA` hasta el final del bloque; una solicitud rechazada o reserva ajena no permite acceso. Al consultar conversaciones se limpian mensajes después de ocho días desde el inicio del bloque; la reserva queda como historial. `SUPERVISOR` no puede acceder a conversaciones ajenas.

## Ejemplo de comprobación pública

```powershell
Invoke-RestMethod 'http://127.0.0.1:8080/api/v1/health'
```

No copies JWT, contraseñas o secretos en comandos compartidos, logs ni capturas. No hay una especificación OpenAPI publicada en el proyecto; confirma este contrato contra `AuthController`, `RecintoController`, `ReservaController`, `ChatController`, sus DTO y las interfaces Android antes de cambiarlo.
