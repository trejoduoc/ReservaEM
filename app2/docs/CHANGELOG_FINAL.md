# Changelog de cierre documental — ReSEM

## 15 de diciembre de 2026

- Se actualizó el estado de integración: AVD Android Studio `emulator-5554` online, health backend `UP`, URL debug instalada `http://10.0.2.2:8080/` y login/perfil confirmados tras reconstruir el backend.
- Se registró que las cuentas demo locales de encargado y supervisor existen y fueron verificadas después de reiniciar el servicio; el seed quedó desactivado y no se documentaron contraseñas.
- Se anotó la verificación visual del usuario de los títulos y textos largos en pantallas Encargado y ADMIN.
- Se registraron las confirmaciones manuales de Clima con recuperación al reconectar, temas claro/oscuro/sistema y apertura del editor Calendar; no hay capturas permanentes y Clima sin red no se probó.
- Se documentó la corrida del 15/12: 82 pruebas Android JVM, 39 backend y 4 instrumentadas aprobadas. Cobertura: 98,44 %/91,14 % en el alcance `ViewModel`/`Repository`; el agregado Android JVM+backend es 29,7 %/28,3 % (líneas/ramas), bajo el 80 % global.
- Se separaron el APK debug firmado/verificado e instalado del APK release, que sigue bloqueado por ausencia de endpoint HTTPS y credenciales de una llave nueva.
- Se añadieron ficha técnica final, guías de ejecución/emulador, matriz de permisos, contrato API canónico y este changelog; se corrigieron enlaces y estados obsoletos.

## Límite del registro

Las mejoras autorizadas de código y documentación se publicaron selectivamente en GitHub: commit `713ba4c`, incorporado en `main` mediante el merge `1a04cde`. Se excluyeron las preferencias locales de `.idea` y la eliminación local de `informacion proyecto.txt`; no se incluyeron secretos, certificados privados, contraseñas, capturas inventadas ni datos de usuarios. Los archivos que ya figuraban eliminados en la rama remota se conservaron eliminados.
