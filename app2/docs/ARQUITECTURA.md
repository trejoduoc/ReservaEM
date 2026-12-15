# Arquitectura vigente de ReSEM

## Alcance verificado

La implementación actual es Android nativo en Kotlin/Jetpack Compose, una API REST Spring Boot y persistencia SQLite en el backend. Android consume la API con Retrofit/Gson y OkHttp; Open-Meteo usa un cliente HTTP público separado, sin reenviar el JWT. Firebase/Firestore no es fuente de datos vigente. La información de usuarios, reservas, mensajes, asignaciones y recintos se mantiene en SQLite; Docker Compose conserva el archivo bajo el volumen `resem-data`. Los cuatro roles son `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`.

La integración debug se verificó en el AVD Android Studio existente `Pixel_5` (`emulator-5554 device`) con `http://10.0.2.2:8080/`; el usuario confirmó login y perfil después de reconstruir Docker. Esto acredita la ruta local del emulador, no un endpoint público ni una configuración release. APK release firmado, HTTPS y SMTP real continúan pendientes externos.

## Componentes y comunicación

```mermaid
flowchart LR
    Actors[ALUMNO / ADMIN / ENCARGADO_RECINTO / SUPERVISOR] --> UI[Android: Compose y Navigation]
    UI --> VM[ViewModels y lógica de pantalla]
    VM --> Repo[Repositorios y APIs Retrofit]
    Repo --> Client[OkHttp: JWT para API propia]
    Client --> API[Spring Boot: controladores REST]
    API --> Service[Servicios: reglas y autorización]
    Service --> RepoDB[Spring Data JPA]
    RepoDB --> DB[(SQLite)]
    API --> Mail[SMTP opcional: recuperación de contraseña]
    API --> Session[JWT: roles y subject]
    VM --> Weather[Cliente Retrofit público]
    Weather --> Meteo[Open-Meteo HTTPS]
    Container[Docker Compose] -. contiene y persiste .-> API
    Container -. volumen /data .-> DB
```

`AuthViewModel` administra la autenticación Android; la sesión se conserva mediante `SessionStore` y el cliente de API agrega el token. Varias pantallas realizan llamadas mediante `ReservationsApi`; no todas las operaciones están centralizadas en un único ViewModel/Repository, por lo que la arquitectura MVVM es parcial y no se presenta como separación completa.

## Persistencia y modelo lógico

```mermaid
erDiagram
    USUARIO ||--o{ RESERVA : solicita
    RECINTO ||--o{ RESERVA : recibe
    USUARIO ||--o{ RECINTO : administra_asignado
    RESERVA ||--o{ MENSAJE : agrupa
    USUARIO ||--o{ PASSWORD_RESET_TOKEN : recibe
    USUARIO {
        string id PK
        string correo
        string nombre
        string passwordHash
        string rol
        int versionCredenciales
    }
    RECINTO {
        string id PK
        string nombre
        string estado
        int cuposTotales
        string encargadoId
    }
    RESERVA {
        string id PK
        string usuarioId
        string recintoId
        string fecha
        string hora
        string estado
        instant timestamp
    }
    MENSAJE {
        string id PK
        string reservaId
        string senderId
        string body
        instant timestamp
    }
    PASSWORD_RESET_TOKEN {
        string tokenHash PK
        string usuarioId
        instant expiraEn
    }
```

El diagrama expresa asociaciones lógicas por identificadores escalares. Las entidades actuales no declaran asociaciones JPA `@ManyToOne`/`@OneToMany`; no debe suponerse que las claves foráneas estén modeladas por Hibernate. La conexión Docker configura SQLite en `/data/resem.db` y el volumen nombrado persiste esa ruta. Las verificaciones anteriores acreditan conservación tras reinicio de ese contenedor/volumen, no recuperación ante pérdida del volumen ni operación multiinstancia.

## Flujo de creación de una reserva

```mermaid
sequenceDiagram
    actor A as Alumno
    participant UI as Android Compose
    participant API as ReservaController
    participant S as ReservaService
    participant DB as SQLite/JPA
    A->>UI: Elige recinto, fecha y bloque
    UI->>API: POST /api/v1/reservas + JWT
    API->>S: Request validada + usuario autenticado
    S->>S: Valida fecha futura, bloque y solapamiento
    S->>DB: Comprueba estado/cupos y guarda PENDIENTE
    DB-->>S: Reserva persistida
    S-->>UI: 201 + ReservaResponse
    UI-->>A: Muestra solicitud pendiente
```

El servidor es la autoridad para fechas, capacidad, solapamiento, propiedad, estado del recinto y transición de aprobación/rechazo. `PENDIENTE` y `APROBADA` cuentan como ocupación activa; `RECHAZADA` libera cupo. La disponibilidad se calcula con bloques de una hora e inicios cada 30 minutos, dentro de 08:00–20:00. El servicio aplica bloqueo por recinto/fecha en una instancia; la prueba de concurrencia cubre una JVM, SQLite de archivo y pool de una conexión, no coordinación multiinstancia.

## Seguridad y límites

- `SecurityConfig` es stateless; salud y autenticación son públicos y el resto de rutas exige autenticación.
- Contraseñas con BCrypt; JWT firmado con clave externa al repositorio, expiración configurable por `JWT_EXPIRATION_MS` (12 h predeterminadas en configuración actual).
- Registro público siempre asigna `ALUMNO`; la autorización por rol se verifica en servidor. `ENCARGADO_RECINTO` solo modifica disponibilidad/estado de recintos asignados; `SUPERVISOR` solo lee reservas e informes. La asignación de encargado es exclusiva de `ADMIN`.
- Perfil `/api/v1/auth/me` permite cambiar el nombre propio, nunca correo o rol. El selector de galería copia una imagen de hasta 5 MB a almacenamiento privado local asociado al ID de usuario; no la envía al backend.
- Recuperación de clave por correo está desactivada por defecto. Cuando se habilita con SMTP externo, el token aleatorio se guarda como SHA-256, expira y su consumo invalida sesiones previas mediante `versionCredenciales`.
- El seed demo requiere `DEMO_USERS_ENABLED=true`, un `DEMO_USERS_PASSWORD` local de 8–72 caracteres (máximo 72 bytes UTF-8) y un entorno `development`, `evaluation` o `test`; al habilitarse, sincroniza la contraseña de alias reservados sin cambiar sus roles/nombres. No usarlo detrás de un servicio público.
- HTTP claro solo está permitido en `debug`; un `release` requiere una base HTTPS elegida y disponible. No se verificó despliegue público ni acceso desde teléfono físico.
- La app consulta cambios mediante sondeo en algunas pantallas (20 s alumno, 30 s administración); no es sincronización en tiempo real.

## Código principal

| Responsabilidad | Rutas representativas |
|---|---|
| Android | `app/src/main/java/com/sebatrejo/resem/ui`, `data/network`, `data/reservations`, `data/weather`, `data/auth` |
| Backend REST | `backend/src/main/java/com/sebatrejo/resem/backend/{auth,reservations,recintos,chat}` |
| SQLite/configuración | `backend/src/main/resources/application.properties`, `docker-compose.yml`, `backend/Dockerfile` |
| Pruebas | `app/src/test`, `app/src/androidTest`, `backend/src/test` |
