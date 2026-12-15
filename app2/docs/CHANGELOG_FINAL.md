# Changelog de cierre documental — ReSEM

## 15 de diciembre de 2026

- Se actualizó el estado de integración: AVD Android Studio `emulator-5554` online, health backend `UP`, URL debug instalada `http://10.0.2.2:8080/` y login/perfil confirmados tras reconstruir el backend.
- Se registró que las cuentas demo locales de encargado y supervisor existen y fueron verificadas después de reiniciar el servicio; el seed quedó desactivado y no se documentaron contraseñas.
- Se anotó la verificación visual del usuario de los títulos y textos largos en pantallas Encargado y ADMIN.
- Se documentó la corrida del 15/12: 82 pruebas Android JVM, 39 backend y 4 instrumentadas aprobadas. Cobertura: 98,44 %/91,14 % en el alcance `ViewModel`/`Repository`; el agregado Android JVM+backend es 29,7 %/28,3 % (líneas/ramas), bajo el 80 % global.
- Se separaron el APK debug firmado/verificado e instalado del APK release, que sigue bloqueado por ausencia de endpoint HTTPS y credenciales de una llave nueva.
- Se añadieron ficha técnica final, guías de ejecución/emulador, matriz de permisos, contrato API canónico y este changelog; se corrigieron enlaces y estados obsoletos.

## Límite del registro

Este documento resume evidencia de la sesión, no un commit ni una publicación. Los cambios permanecen en el árbol de trabajo local; las eliminaciones existentes y preferencias personales de `.idea` se conservaron. No se incluyeron secretos, certificados privados, contraseñas, capturas inventadas ni datos de usuarios.
