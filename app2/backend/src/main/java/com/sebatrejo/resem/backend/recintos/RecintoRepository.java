package com.sebatrejo.resem.backend.recintos;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecintoRepository extends JpaRepository<RecintoEntity, String> {
    List<RecintoEntity> findAllByOrderByNombreAsc();

    List<RecintoEntity> findAllByEncargadoIdOrderByNombreAsc(String encargadoId);
}