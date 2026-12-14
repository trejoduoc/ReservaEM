package com.sebatrejo.resem.backend.reservations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Set;

public interface ReservaRepository extends JpaRepository<ReservaEntity, String> {
    List<ReservaEntity> findAllByUsuarioIdOrderByTimestampDesc(String usuarioId);

    List<ReservaEntity> findAllByOrderByTimestampDesc();

    List<ReservaEntity> findAllByRecintoIdAndFecha(String recintoId, String fecha);

    List<ReservaEntity> findAllByRecintoIdAndFechaAndEstadoIn(String recintoId, String fecha, Set<String> estados);

    List<ReservaEntity> findAllByUsuarioIdAndRecintoIdAndFecha(String usuarioId, String recintoId, String fecha);

    List<ReservaEntity> findAllByUsuarioIdAndRecintoIdAndFechaAndEstadoIn(
            String usuarioId,
            String recintoId,
            String fecha,
            Set<String> estados
    );
}