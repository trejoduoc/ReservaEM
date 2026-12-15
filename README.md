# ReSEM — Gestión de reservas deportivas

Aplicación Android para solicitar y administrar reservas de recintos deportivos de la Escuela Militar. La carpeta vigente es `app2`: contiene la app Kotlin/Jetpack Compose y una API propia Spring Boot, protegida con JWT, que usa SQLite persistente en Docker.

## Funciones principales

- Alumnos consultan recintos y disponibilidad, crean reservas, revisan su estado y conversan con administración por solicitud.
- Administración puede actualizar el estado de recintos y aprobar o rechazar reservas.
- El backend valida roles, propiedad de solicitudes, horarios y cupos; SQLite es la única fuente de verdad.
- Open-Meteo entrega el pronóstico. La app también incluye ayuda local y preparación de eventos para el calendario del dispositivo.

La aplicación vigente ya no utiliza Firebase Authentication ni Firestore. No se migran automáticamente cuentas o datos históricos de Firebase.

## Inicio rápido

Abre `app2` como proyecto en Android Studio y consulta [`app2/README.md`](app2/README.md) para los requisitos, el arranque Docker, las cuentas de prueba, las pruebas y las limitaciones conocidas. El backend se ejecuta en `http://127.0.0.1:8080`. En esta configuración, el emulador se validó con `adb reverse tcp:8080 tcp:8080` y la app configurada con `http://127.0.0.1:8080/`; los pasos están en la guía de `app2`.

## Documentación

- [`app2/README.md`](app2/README.md): guía para clonar, iniciar y probar la solución vigente.
- [`app2/backend/README.md`](app2/backend/README.md): configuración y contrato REST del backend.
- [`app2/PROYECTO_ESTADO.md`](app2/PROYECTO_ESTADO.md): implementación comprobada y trabajo pendiente.
- [`app2/docs/FICHA_TECNICA_FINAL.md`](app2/docs/FICHA_TECNICA_FINAL.md) y [`app2/docs/ARQUITECTURA.md`](app2/docs/ARQUITECTURA.md): ficha de entrega, diagramas, componentes y modelo de datos.
- [`app2/docs/API_ENDPOINTS.md`](app2/docs/API_ENDPOINTS.md): contrato REST canónico; `ENDPOINTS_API.md` queda como enlace de compatibilidad.
- [`app2/docs/GUIA_EJECUCION.md`](app2/docs/GUIA_EJECUCION.md), [`app2/docs/GUIA_EMULADOR.md`](app2/docs/GUIA_EMULADOR.md), [`app2/docs/MATRIZ_PERMISOS.md`](app2/docs/MATRIZ_PERMISOS.md), [`app2/docs/GUIA_DEMO.md`](app2/docs/GUIA_DEMO.md), [`app2/docs/GUIA_DEFENSA.md`](app2/docs/GUIA_DEFENSA.md), [`app2/docs/EVIDENCIAS.md`](app2/docs/EVIDENCIAS.md) y [`app2/docs/PENDIENTES.md`](app2/docs/PENDIENTES.md): ejecución, permisos, demostración y límites.
- [`app2/docs/MATRIZ_CUMPLIMIENTO.md`](app2/docs/MATRIZ_CUMPLIMIENTO.md) y [`app2/docs/REPORTE_PRUEBAS.md`](app2/docs/REPORTE_PRUEBAS.md): estados y resultados medidos.
- [`PROYECTO_DETALLE_TECNICO.md`](PROYECTO_DETALLE_TECNICO.md): arquitectura y flujo técnico.
- [`app2/docs/historico/README.md`](app2/docs/historico/README.md): índice del material técnico legado Firebase/Firestore/H2; no es arquitectura ni guía de ejecución vigente.

## Integrantes y datos académicos

- Sebastian Trejo
- Felipe Galdames
- Leonard Hernandez
- Rodrigo Zúñiga

- **Docente:** Exequiel Molina
- **Asignatura:** Desarrollo de Aplicaciones Móviles
- **Sección:** 001D