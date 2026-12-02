package com.sebatrejo.resem.backend.api;

import java.time.Instant;
import java.util.List;

public record ReservaResponse(
        String id,
        String usuarioId,
        String usuarioNombre,
        String usuarioCorreo,
        String recintoId,
        String recintoNombre,
        String fecha,
        String hora,
        String estado,
        Instant timestamp,
        int cupos,
        List<String> slotKeys
) {
}