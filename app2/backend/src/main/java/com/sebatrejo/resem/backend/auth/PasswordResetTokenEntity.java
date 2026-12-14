package com.sebatrejo.resem.backend.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetTokenEntity {
    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false)
    private String usuarioId;

    @Column(nullable = false)
    private Instant expiraEn;

    protected PasswordResetTokenEntity() {
    }

    public PasswordResetTokenEntity(String tokenHash, String usuarioId, Instant expiraEn) {
        this.id = tokenHash;
        this.usuarioId = usuarioId;
        this.expiraEn = expiraEn;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public Instant getExpiraEn() {
        return expiraEn;
    }
}