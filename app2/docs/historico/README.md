# Archivo histórico de documentación

Este directorio identifica documentos de etapas anteriores para evitar que sus diseños o pruebas se confundan con la arquitectura vigente.

## Ficha técnica con Firebase/Firestore/H2

[`../../ficha-tecnica-mejoras.md`](../../ficha-tecnica-mejoras.md) conserva íntegra la ficha de mejoras fechada el 2 de diciembre de 2026. Describe la etapa anterior de Android/Firebase Authentication/Firestore y un backend de demostración con H2 no conectado a las pantallas. No describe el sistema actual, no se debe usar como guía de ejecución y no se modifica al actualizar la ficha final.

Su contenido histórico incluye las mejoras visuales y de agenda de aquella etapa, los avances parciales 1–8, conceptos de defensa y pendientes de integración que fueron superados después. La ficha vigente de entrega está en [`../FICHA_TECNICA_FINAL.md`](../FICHA_TECNICA_FINAL.md); la arquitectura actual se documenta en [`../ARQUITECTURA.md`](../ARQUITECTURA.md).

Los documentos de arquitectura vigentes no usan Firebase/Firestore ni H2 como almacenamiento de ejecución; el backend Spring Boot persiste SQLite. H2 se conserva en las pruebas automatizadas.
