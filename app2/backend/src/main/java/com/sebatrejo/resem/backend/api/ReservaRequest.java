package com.sebatrejo.resem.backend.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReservaRequest(
        @NotBlank @Size(max = 128) String recintoId,
        @NotBlank String fecha,
        @NotBlank String hora
) {
}