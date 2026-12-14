package com.sebatrejo.resem.backend.recintos;

public record RecintoResponse(
        String id,
        String nombre,
        String descripcion,
        String estado,
        int cuposTotales,
        String encargadoId
) {
    static RecintoResponse from(RecintoEntity recinto) {
        return new RecintoResponse(
                recinto.getId(), recinto.getNombre(), recinto.getDescripcion(),
                recinto.getEstado(), recinto.getCuposTotales(), recinto.getEncargadoId()
        );
    }
}