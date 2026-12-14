package com.sebatrejo.resem.backend.auth;

public record UsuarioResponse(String id, String nombre, String correo, String rol) {
    public static UsuarioResponse from(UsuarioEntity usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getCorreo(), usuario.getRol());
    }
}