package com.sebatrejo.resem.backend.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetTokenEntity, String> {
    Optional<PasswordResetTokenEntity> findFirstByUsuarioIdAndExpiraEnAfter(String usuarioId, Instant ahora);

    void deleteAllByUsuarioId(String usuarioId);
}