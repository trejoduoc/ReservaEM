package com.sebatrejo.resem.backend.reservations;

import jakarta.validation.constraints.NotBlank;

public record ActualizarEstadoRequest(@NotBlank String estado) {
}