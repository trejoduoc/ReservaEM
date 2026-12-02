package com.sebatrejo.resem.backend.reservations;

import java.time.Instant;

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
        Instant timestamp
) {
    static ReservaResponse from(ReservaEntity reserva) {
        return new ReservaResponse(
                reserva.getId(),
                reserva.getUsuarioId(),
                reserva.getUsuarioNombre(),
                reserva.getUsuarioCorreo(),
                reserva.getRecintoId(),
                reserva.getRecintoNombre(),
                reserva.getFecha(),
                reserva.getHora(),
                reserva.getEstado(),
                reserva.getTimestamp()
        );
    }
}