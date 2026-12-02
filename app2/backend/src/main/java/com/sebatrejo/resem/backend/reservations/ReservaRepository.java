package com.sebatrejo.resem.backend.reservations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservaRepository extends JpaRepository<ReservaEntity, String> {
    List<ReservaEntity> findAllByUsuarioIdOrderByTimestampDesc(String usuarioId);
}