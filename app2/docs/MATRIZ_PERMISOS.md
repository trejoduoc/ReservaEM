# Matriz de permisos de ReSEM

La autorización efectiva se aplica en backend; la visibilidad de controles Compose no sustituye los permisos del servidor. Estados: **Permitido** según rutas/reglas inspeccionadas; **Condicional** depende de propiedad o asignación; **Denegado** para el rol indicado.

| Acción/API | ADMIN | ALUMNO | ENCARGADO_RECINTO | SUPERVISOR |
|---|---|---|---|---|
| Consultar perfil propio (`GET /auth/me`) | Permitido | Permitido | Permitido | Permitido |
| Editar nombre propio (`PUT /auth/me`) | Permitido | Permitido | Permitido | Permitido |
| Registro público | No eleva privilegios; endpoint público crea `ALUMNO` | Permitido, crea `ALUMNO` | No puede autoasignarse | No puede autoasignarse |
| Consultar recintos | Todos | Todos | Solo asignados | Todos |
| Consultar disponibilidad | Todos | Todos | Solo asignados | Según acceso autenticado |
| Cambiar estado de recinto | Permitido | Denegado | Condicional: solo asignado | Denegado |
| Asignar encargado a recinto | Permitido | Denegado | Denegado | Denegado |
| Listar reservas | Todas | Solo propias | No tiene listado global | Todas, solo lectura |
| Consultar reserva por ID | Permitido | Condicional: solo propietaria | No concedido como listado global | Permitido, lectura |
| Crear reserva | Denegado | Permitido | Denegado | Denegado |
| Resolver solicitud (`APROBADA`/`RECHAZADA`) | Permitido | Denegado | Denegado | Denegado |
| Eliminar/cancelar reserva | Permitido | Condicional: propia | Denegado | Denegado |
| Leer/enviar chat | Conversaciones permitidas para administración | Condicional: participante/propietario y chat vigente | Denegado | Denegado |

## Límites de la evidencia

- `RoleAuthorizationTest`, `ReservaControllerTest`, `ChatControllerTest` y `AuthFlowTest` cubren denegaciones, roles y propiedad mediante pruebas backend; las pantallas no demuestran por sí solas un permiso.
- El encargado no gestiona solicitudes: solo cambia estado/disponibilidad de sus recintos asignados.
- El supervisor es de solo lectura y no accede a conversaciones ajenas.
- El comportamiento de recursos nuevos debe agregarse a pruebas negativas por rol antes de considerarlo verificado.

Referencias: `backend/src/main/java/com/sebatrejo/resem/backend/auth/SecurityConfig.java`, `recintos/RecintoController.java`, `reservations/ReservaController.java`, `chat/ChatController.java` y `backend/src/test/java/com/sebatrejo/resem/backend/roles/RoleAuthorizationTest.java`.
