# Contratos REST actuales

Base local: `http://127.0.0.1:8080/`. Los recursos requieren `Authorization: Bearer <JWT>`, excepto salud, login/registro y los dos endpoints públicos de recuperación. `/api/v1/auth/me` requiere JWT. La ruta de disponibilidad usa parámetros `fecha` repetibles. Los formatos aceptados por el servicio para fechas son ISO (`yyyy-MM-dd`) o `dd/MM/yyyy`; la disponibilidad normaliza internamente a `dd/MM/yyyy`. La respuesta exacta de errores puede variar fuera del manejador de reservas; no se asume un formato uniforme para toda la API.

## Salud y autenticación

| Método y ruta | Acceso | Respuesta / comportamiento |
|---|---|---|
| `GET /api/v1/health` | Público | `200`, `{"status":"UP"}`. |
| `POST /api/v1/auth/register` | Público | `201`; registra una cuenta `ALUMNO` y entrega `token` y `usuario`. No acepta asignación de rol desde cliente. |
| `POST /api/v1/auth/login` | Público | `200`; correo o alias de demo y contraseña; credenciales inválidas producen `401`. |
| `GET /api/v1/auth/me` | Cualquier usuario autenticado | Devuelve el perfil de la sesión actual. |
| `PUT /api/v1/auth/me` | Cualquier usuario autenticado | Actualiza solo `nombre` (1–100 caracteres); ignora cualquier campo de rol/correo enviado por el cliente. |
| `POST /api/v1/auth/forgot-password` | Público | `202`; siempre responde el mismo mensaje para impedir enumerar correos; envía enlace solo si SMTP está habilitado. |
| `POST /api/v1/auth/reset-password` | Público | `204`; requiere token válido, no usado y no expirado, y contraseña de 8–72 caracteres (máx. 72 bytes UTF-8). Invalida sesiones previas. |

Registro: `nombre` no vacío (máx. 100), `correo` válido (máx. 180), `password` de 8–72 caracteres. Login recibe `correo` (o alias) y `password`. `AuthResponse` contiene `token` y `usuario` con `id`, `nombre`, `correo`, `rol`. Los enlaces usan el deep link `resem://password-reset?token=...` y duran 15 minutos por defecto; no habilites recuperación en Compose sin `MAIL_HOST`, `MAIL_FROM` y credenciales SMTP locales válidas. Las pruebas simulan el correo, no demuestran entrega real.

## Recintos y disponibilidad

| Método y ruta | Acceso | Comportamiento |
|---|---|---|
| `GET /api/v1/recintos` | JWT | `ADMIN`, `ALUMNO`, `SUPERVISOR`: todos; `ENCARGADO_RECINTO`: solo los asignados. Incluye `encargadoId`. |
| `GET /api/v1/recintos/{id}/disponibilidad?fecha=dd/MM/yyyy` | JWT | Acepta una o más fechas; devuelve `fecha`, `estado`, `capacidad`, `cuposPorBloque`. Encargado limitado a asignaciones propias. |
| `GET /api/v1/recintos/encargados` | Solo `ADMIN` | Lista las cuentas que tienen rol `ENCARGADO_RECINTO`. |
| `PUT /api/v1/recintos/{id}/encargado` | Solo `ADMIN` | Cuerpo `{"usuarioId":"..."}`; el usuario debe tener rol `ENCARGADO_RECINTO`. |
| `PUT /api/v1/recintos/{id}/estado` | `ADMIN` o encargado asignado | Recibe `{"estado":"DISPONIBLE"}`, `MANTENCION` o `NO_DISPONIBLE`; se valida la asignación en backend. |

Los bloques empiezan cada 30 minutos entre 08:00 y 19:00, duran una hora y el cierre es a las 20:00. Los estados de disponibilidad incluyen `DISPONIBLE`, `PARCIAL`, `COMPLETO`, `CERRADO` y `SIN_HORARIOS` según los datos y la hora consultada.

## Reservas

| Método y ruta | Acceso | Comportamiento |
|---|---|---|
| `GET /api/v1/reservas` | JWT | `ALUMNO`: propias; `ADMIN`/`SUPERVISOR`: todas; encargado no obtiene reservas globales. |
| `GET /api/v1/reservas/{id}` | JWT | Propietario, `ADMIN` o `SUPERVISOR`; el acceso ajeno de `ALUMNO` se deniega. |
| `POST /api/v1/reservas` | Solo `ALUMNO` | Crea `PENDIENTE`; `201`. Cuerpo: `{"recintoId":"1","fecha":"15/12/2026","hora":"19:00 - 20:00"}`. |
| `PUT /api/v1/reservas/{id}/estado` | Solo `ADMIN` | Cuerpo `{"estado":"APROBADA"}` o `{"estado":"RECHAZADA"}`; se resuelve una solicitud pendiente. |
| `DELETE /api/v1/reservas/{id}` | Propietario o `ADMIN` | Elimina la reserva autorizada y responde `204`; estados y propiedad se validan en backend. |

`ReservaResponse` devuelve `id`, `usuarioId`, `usuarioNombre`, `usuarioCorreo`, `recintoId`, `recintoNombre`, `fecha`, `hora`, `estado` y `timestamp`. El backend verifica fecha futura, intervalo, disponibilidad/capacidad, solapamiento y duplicidad; no confiar solo en validaciones Android. Errores de solicitud incluyen `400`, `403`, `404` y `409` según el caso; aprobación vencida devuelve conflicto.

## Mensajes

| Método y ruta | Acceso | Comportamiento |
|---|---|---|
| `GET /api/v1/mensajes/conversaciones` | JWT | `ALUMNO`: conversaciones propias; `ADMIN`: conversaciones visibles para administración. |
| `GET /api/v1/reservas/{id}/mensajes` | Solicitante o `ADMIN` | Lista mensajes autorizados y chat vigente. |
| `POST /api/v1/reservas/{id}/mensajes` | Solicitante o `ADMIN` | Cuerpo `{"body":"Mensaje de prueba"}`; límite 2.000 caracteres; `201`. |

El rol `SUPERVISOR` es de solo lectura y no puede crear, cancelar ni aprobar reservas, modificar recintos ni acceder a conversaciones ajenas. `ENCARGADO_RECINTO` solo administra disponibilidad/estado de recintos asignados y no puede gestionar solicitudes. Solo `ADMIN` puede asignar encargados y resolver solicitudes.

El chat está habilitado para reservas `PENDIENTE` o `APROBADA` hasta el fin del bloque de una hora. Una solicitud rechazada, un chat expirado o una reserva ajena no permite acceder. En la consulta de conversaciones, mensajes se purgan al superar ocho días desde el inicio del bloque; la reserva queda como historial.

## Ejemplos PowerShell sin credenciales embebidas

```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/v1/health
```

Para rutas autenticadas, crea el token iniciando sesión y asígnalo a una variable local sin imprimirlo ni guardarlo en el repositorio. No incluyas JWT, contraseñas ni secretos en capturas o documentación compartida.

## Referencias de implementación

Los contratos se derivan de `backend/src/main/java/com/sebatrejo/resem/backend/*/*Controller.java`, sus `*Request`/`*Response`, servicios asociados y las interfaces Android `ReservationsApi` y `AuthApi`. No hay una especificación OpenAPI publicada en el proyecto; confirma este documento contra el código antes de cualquier cambio de contrato.
