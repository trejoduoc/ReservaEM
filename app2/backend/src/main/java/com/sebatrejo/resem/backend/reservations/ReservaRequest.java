package com.sebatrejo.resem.backend.reservations;

import jakarta.validation.constraints.NotBlank;

public record ReservaRequest(
        @NotBlank String recintoId,
        @NotBlank String fecha,
        @NotBlank String hora
) {
}