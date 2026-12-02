package com.sebatrejo.resem.backend.api;

import jakarta.validation.constraints.NotBlank;

public record ReservaStatusRequest(@NotBlank String estado) {
}