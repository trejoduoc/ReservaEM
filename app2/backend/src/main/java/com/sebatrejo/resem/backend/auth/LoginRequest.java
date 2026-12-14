package com.sebatrejo.resem.backend.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Size(max = 180) String correo, @NotBlank String password) {
}