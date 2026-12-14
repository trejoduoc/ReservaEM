# Pendientes y tareas verificables

## Bloqueos y estado

| Prioridad | Requisito | Estado | Acción y evidencia de cierre |
|---|---|---|---|
| P0 | Ejecutar `app` en Android Studio | BLOQUEADO por ADB | `adb devices -l` continúa mostrando `emulator-5554 offline` aunque el proceso del Pixel esté activo. `adb reconnect offline` y el apagado ordenado vía ADB no recuperaron el transporte; no se borraron datos ni se lanzó otro AVD. En Android Studio → Device Manager, usar `Cold Boot Now` (no `Wipe Data`), esperar `device`, repetir `adb reverse` y Run; guardar el log completo si persiste. |
| P1 | Validación visual de cuatro roles | IMPLEMENTADO, PENDIENTE DE VALIDACIÓN | Backend y Android implementan `ADMIN`, `ALUMNO`, `ENCARGADO_RECINTO` y `SUPERVISOR`; las pruebas backend cubren privilegios y acceso a recintos asignados. Recorrer login, asignación, 403 para recinto no asignado y lectura de supervisor al recuperar ADB. |
| P1 | Recuperación de contraseña y perfil | IMPLEMENTADO, BLOQUEADO para entrega real por SMTP | Hay endpoints y pantallas; token aleatorio se guarda como hash, dura 15 minutos, es de un uso e invalida sesiones previas. Pruebas usan SMTP simulado; configurar proveedor SMTP de evaluación mediante variables locales y validar correo/deep link, sin compartir credenciales. Perfil edita solo nombre; correo/rol no son editables. |
| P1 | Segundo recurso nativo | IMPLEMENTADO, PENDIENTE DE VALIDACIÓN VISUAL | Calendar (`ACTION_INSERT`) y selección de galería con picker del sistema; la foto queda privada en el dispositivo y limitada a 5 MB. Probar ambos recursos en Pixel y registrar evidencia no sensible. |
| P1 | Cobertura de lógica ≥80 % | VERIFICADO en scope Android ViewModel/Repository | `:androidLogicCoverage` (14/12): 19 clases, 98,44 % líneas (189/192) y 91,14 % ramas (72/79); sin exclusiones personalizadas. Ejecutar esa tarea al cambiar estas clases; no presentar el agregado completo como ≥80 %. |
| P0 | APK release firmado | BLOQUEADO por credenciales de distribución seguras | No utilizar el keystore cuya contraseña se compartió. El propietario debe crear una llave nueva fuera del repo, guardarla y respaldarla de forma segura, e ingresar ruta/alias/contraseñas solo en su entorno local; después compilar release, ejecutar `apksigner verify`, instalar, abrir y registrar hash. No publicar el `.jks` privado aunque el PDF 2025 lo mencione; consultar una entrega segura al docente. |
| P0 | Endpoint del release | BLOQUEADO por decisión/infraestructura externa | Elegir backend de evaluación accesible por HTTPS. No usar `10.0.2.2`, loopback ni HTTP para un APK release y no exponer el backend actual a Internet. |
| P1 | Cobertura agregada reciente | PARCIAL | Reportes actuales del 14/12: Android JVM 17,33 %/20,75 %, backend 91,64 %/72,68 %, agregado 29,27 %/27,47 % (líneas/ramas). El agregado no sustituye la métrica EFT: `:androidLogicCoverage` informa 98,44 %/91,14 % (189/192 líneas, 72/79 ramas) para 19 clases. La cobertura global Android sigue baja. |
| P1 | Docker clean build | BLOQUEADO por motor Docker | `docker info --format '{{.ServerVersion}}'` volvió a fallar el 14/12 porque no existe el pipe del motor. El plugin personalizado sí se cargó en Gradle local. Cuando Docker Desktop funcione, ejecutar build sin caché, revisar logs, health y volumen; no borrar el volumen. |
| P1 | Revalidación instrumentada | BLOQUEADO por ADB | La última ejecución es 4/4 en Pixel 5 el 13/12; el dispositivo reporta `offline` el 14/12. Repetir cuando vuelva a estar online y guardar XML frescos. |
| P1 | Pauta de evaluación | PARCIAL | La EFT DSY1105 de 2025 aplica según confirmación del usuario; no se hallaron instrucciones específicas de Parciales 4/5. Revisar la rúbrica entregada y conservar resguardo privado de la llave de firma: nunca publicar el `.jks` privado aunque el PDF lo mencione. |
| P2 | Cancelación, sondeo, clima, temas, perfil, galería y deep link | PENDIENTE de validación manual | Ejecutar `docs/EVIDENCIAS.md` en emulador con ADB online; SMTP real se prueba solo con configuración local segura. Guardar capturas sin datos sensibles. |
| P2 | Dispositivo físico | PENDIENTE | No configurar acceso LAN hasta decidir alcance; si se necesita, limitar firewall/red y usar transporte seguro. No exponer Compose públicamente. |
| P2 | Documentación académica completa | PARCIAL | Se añadieron arquitectura, endpoints, demo, defensa, evidencias y este backlog. Revisar contra pauta y sustituir estados solo con evidencia nueva. |
| P2 | Revisión previa a GitHub | PENDIENTE | `git diff --check` señala una línea vacía al final de `AdminHomeScreen.kt` y un aviso LF/CRLF del manifest; no se alteraron más cambios locales. Revisar todo el diff y `.idea`; seleccionar archivos deliberadamente y comprobar que no se incluya keystore, secreto, `.env`, DB, APK o salida generada. No se hizo commit/push. |

## Backlog propuesto para Trello (basado en trabajo real)

1. **Verificar Docker clean build** — reparar/levantar Docker Desktop; el Dockerfile ya copia `buildSrc`; cerrar con log de build, `docker compose ps` y `/api/v1/health`.
2. **Mantener cobertura del scope EFT** — `:androidLogicCoverage` ya supera 80 % en líneas/ramas; regenerar después de cambios y ampliar pruebas de clases Android fuera de ese scope cuando corresponda.
3. **Recibir y mapear pauta P4/P5** — identificar requisito, métrica, evidencia y criterios exactos.
4. **Crear/usar llave release segura** — el propietario crea y respalda llave nueva; configurar Gradle mediante variables locales; nunca incluir archivo o secretos en Git.
5. **Definir endpoint HTTPS de evaluación** — escoger entorno controlado, revisar persistencia y probar desde emulador; evitar exponer demo actual.
6. **Validación Android pendiente** — cancelar, sondeo, clima, temas, calendario; adjuntar capturas y resultado real.
7. **Repetir suites y cobertura** — obtener ejecución completa en un entorno estable, registrar conteos XML y reportes.
8. **Auditar cambios y preparar GitHub** — excluir `.idea` personal y artefactos/secretos, revisar documentos y mostrar diff antes del commit.
9. **Auditoría final y práctica de defensa** — comprobar checklist; practicar los tres ejercicios propuestos en `GUIA_DEFENSA.md`.

La EFT DSY1105 de 2025 es aplicable según confirmación del usuario. `:androidLogicCoverage` verifica 98,44 % de líneas y 91,14 % de ramas en 19 clases `ViewModel`/`Repository`; el agregado global permanece bajo 80 %. Los flujos de roles, perfil, selector de galería y recuperación están implementados, pero no verificados visualmente o con SMTP real.

No se asignan responsables, fechas ni avances individuales porque no hay evidencia disponible para ello.
