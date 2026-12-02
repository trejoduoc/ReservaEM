package com.sebatrejo.resem.backend.api;

public record RecintoResponse(
        String id,
        String nombre,
        String descripcion,
        String estado,
        int cuposTotales
) {
}