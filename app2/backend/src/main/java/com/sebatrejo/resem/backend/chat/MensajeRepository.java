package com.sebatrejo.resem.backend.chat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MensajeRepository extends JpaRepository<MensajeEntity, String> {
    List<MensajeEntity> findAllByReservaIdOrderByTimestampAsc(String reservaId);

    Optional<MensajeEntity> findFirstByReservaIdOrderByTimestampDesc(String reservaId);

    void deleteAllByReservaId(String reservaId);
}