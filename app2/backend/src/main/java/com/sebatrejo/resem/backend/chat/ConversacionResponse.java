package com.sebatrejo.resem.backend.chat;

import com.sebatrejo.resem.backend.reservations.ReservaEntity;

import java.time.Instant;

public record ConversacionResponse(
        String id,
        String usuarioId,
        String usuarioNombre,
        String recintoNombre,
        String fecha,
        String hora,
        String estado,
        String ultimoMensaje,
        Instant timestamp
) {
    static ConversacionResponse from(ReservaEntity reserva, String ultimoMensaje) {
        return new ConversacionResponse(
                reserva.getId(), reserva.getUsuarioId(), reserva.getUsuarioNombre(), reserva.getRecintoNombre(),
                reserva.getFecha(), reserva.getHora(), reserva.getEstado(), ultimoMensaje, reserva.getTimestamp()
        );
    }
}