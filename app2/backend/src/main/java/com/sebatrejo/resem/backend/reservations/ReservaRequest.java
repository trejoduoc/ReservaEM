package com.sebatrejo.resem.backend.reservations;

import jakarta.validation.constraints.NotBlank;

public record ReservaRequest(
        @NotBlank String usuarioId,
        @NotBlank String usuarioNombre,
        @NotBlank String usuarioCorreo,
        @NotBlank String recintoId,
        @NotBlank String recintoNombre,
        @NotBlank String fecha,
        @NotBlank String hora
) {
}