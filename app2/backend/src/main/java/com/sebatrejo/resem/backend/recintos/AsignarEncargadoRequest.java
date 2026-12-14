package com.sebatrejo.resem.backend.recintos;

import jakarta.validation.constraints.NotBlank;

public record AsignarEncargadoRequest(@NotBlank String usuarioId) {
}