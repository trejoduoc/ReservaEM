# Pendientes y tareas verificables

**Actualizado:** 15 de diciembre de 2026. La sección de estado vigente de abajo sustituye los estados anteriores que todavía aparecen en el registro histórico.

## Estado vigente al 15/12/2026

| Prioridad | Requisito | Estado | Acción de cierre / límite |
|---|---|---|---|
| P0 externo | APK `release` firmado | BLOQUEADO | Crear una llave nueva fuera del repo; configurar credenciales localmente; compilar, verificar con `apksigner` e instalar. No reutilizar la llave comprometida. |
| P0 externo | Backend HTTPS de release | BLOQUEADO | Aún no existe endpoint HTTPS; obtener infraestructura externa y probarla desde release. No usar `10.0.2.2`, loopback ni exponer el Compose local. |
| P1 | Recuperación de contraseña | IMPLEMENTADA; SMTP real pendiente | El token de un uso y su expiración están probados; configurar SMTP privado y verificar entrega/deep link. Los tests no acreditan entrega real. |
| P1 | Roles | PARCIALMENTE VERIFICADOS | Backend cubierto por tests. El usuario confirmó login/perfil de alumno, Encargado y Supervisor y revisión de texto en ADMIN/Encargado; falta recorrido visual documentado de cada permiso y flujo ADMIN completo. |
| P1 | Cobertura EFT | VERIFICADA EN SCOPE VIEWMODEL/REPOSITORY | Corrida 15/12: 19 clases, 98,44 % líneas y 91,14 % ramas. No es cobertura global. |
| P1 | Cobertura agregada | INFORMADA; bajo 80 % | Android JVM 17,2 %/20,8 %, instrumentadas 7,4 %/4,6 %, backend 92,0 %/72,9 % y agregado 29,7 %/28,3 % (líneas/ramas); ver `REPORTE_PRUEBAS.md`. |
| P1 | Docker y SQLite | VERIFICADO EN ESTE CONTENEDOR/VOLUMEN | Backend reconstruido, health `UP`, volumen `app2_resem-data:/data` montado y cuentas demo verificadas tras recreación. No prueba backup ni operación multiinstancia. |
| P1 | Último cupo concurrente | VERIFICADO EN UNA JVM | Dos solicitudes no sobreasignan el último cupo con SQLite de archivo; no demuestra coordinación entre procesos o réplicas. |
| P2 | Funciones visuales complementarias | PARCIALMENTE VERIFICADAS; EVIDENCIA PERMANENTE PENDIENTE | El usuario confirmó que Clima carga y se recupera al restablecer la conexión, que los temas claro/oscuro/sistema funcionan y que Calendar abre el editor desde una reserva aprobada. No hay capturas archivadas; no se probó el estado sin red ni el sondeo con pantalla abierta. La cancelación Android no se ejecutó: el código elimina físicamente la reserva y no conserva estado/historial `CANCELADA`; el usuario no autorizó borrar el registro de prueba y SQLite quedó intacta. |
| P2 | Teléfono físico | FUERA DE VALIDACIÓN | Definir transporte de red seguro antes de configurar LAN. |
| P2 | Pauta P4/P5 adicional | PENDIENTE DE CONFIRMACIÓN | La EFT DSY1105 2025 aplica según el usuario; no se encontraron pautas específicas adicionales de Parciales 4/5. |
| P2 | Revisión/publicación GitHub | PUBLICADO SELECTIVAMENTE; TRELLO PENDIENTE | Las mejoras autorizadas de código y documentación se publicaron en `main` (`713ba4c`; merge remoto `1a04cde`). Se excluyeron las preferencias locales de `.idea`, `.idea/deviceManager.xml` y la eliminación local de `informacion proyecto.txt`; no se publicaron secretos, keystores, `.env`, DB ni APK. Los tres archivos de pauta/PPT ya eliminados en `origin/main` se integraron sin restaurarlos. No se verificó Trello ni la distribución de contribuciones. |

Verificaciones recientes: AVD `Pixel_5` (`emulator-5554 device`), URL debug `http://10.0.2.2:8080/`, login/perfil confirmados por el usuario, APK debug verificado e instalado, y corrida del 15/12 con 82/82 Android JVM, 39/39 backend y 4/4 instrumentadas. La tarea de cobertura instrumentada mostró una advertencia de timeout al consultar una propiedad del dispositivo, pero finalizó con código 0 y generó el informe. Las cuentas `encargado-demo@resem.local` y `supervisor-demo@resem.local` existen en el volumen local; el seed quedó desactivado y la contraseña no se publica.

Comprobación adicional del 15/12: ADB muestra el AVD seleccionado como `device`; el `BuildConfig` debug generado usa `http://10.0.2.2:8080/`; el contenedor `app2-backend-1` está `running`, monta `app2_resem-data:/data` y health responde `UP`. `docker compose ps` no pudo interpolar `JWT_SECRET` en la consola del agente; no se imprimió ni se consultó su valor. La inspección directa del estado y del volumen fue satisfactoria.

## Registro histórico previo al 15/12 (no vigente)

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
