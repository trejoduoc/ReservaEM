package com.sebatrejo.resem.backend.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface UsuarioRepository extends JpaRepository<UsuarioEntity, String> {
    Optional<UsuarioEntity> findByCorreoIgnoreCase(String correo);

    List<UsuarioEntity> findAllByRolOrderByNombreAsc(String rol);
}