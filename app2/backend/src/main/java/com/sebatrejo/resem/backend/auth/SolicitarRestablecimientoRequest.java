package com.sebatrejo.resem.backend.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SolicitarRestablecimientoRequest(
        @NotBlank @Email @Size(max = 180) String correo
) {
}