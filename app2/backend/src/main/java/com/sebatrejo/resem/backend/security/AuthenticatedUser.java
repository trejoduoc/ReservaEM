package com.sebatrejo.resem.backend.security;

public record AuthenticatedUser(String uid, String nombre, String correo, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}