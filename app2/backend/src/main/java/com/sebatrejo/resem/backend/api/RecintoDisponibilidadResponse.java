package com.sebatrejo.resem.backend.api;

import java.util.List;

public record RecintoDisponibilidadResponse(
        String recintoId,
        String estado,
        int cuposTotales,
        List<OcupacionResponse> ocupaciones
) {
    public record OcupacionResponse(String fecha, String hora) {
    }
}