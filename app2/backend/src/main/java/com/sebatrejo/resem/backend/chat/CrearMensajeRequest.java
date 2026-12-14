package com.sebatrejo.resem.backend.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CrearMensajeRequest(@NotBlank @Size(max = 2000) String body) {
}