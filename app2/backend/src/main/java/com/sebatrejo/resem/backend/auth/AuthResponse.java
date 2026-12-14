package com.sebatrejo.resem.backend.auth;

public record AuthResponse(String token, UsuarioResponse usuario) {
}