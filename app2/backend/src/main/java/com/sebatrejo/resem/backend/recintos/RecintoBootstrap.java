package com.sebatrejo.resem.backend.recintos;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class RecintoBootstrap implements ApplicationRunner {
    private final RecintoRepository repository;

    public RecintoBootstrap(RecintoRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) return;
        repository.saveAll(List.of(
                new RecintoEntity("1", "Cancha de Fútbol 1", "Césped sintético", "DISPONIBLE", 12),
                new RecintoEntity("2", "Cancha de Fútbol 2", "Césped sintético", "MANTENCION", 12),
                new RecintoEntity("3", "Gimnasio Principal", "Multiuso / Básquetbol", "DISPONIBLE", 20),
                new RecintoEntity("4", "Cancha de Tenis 1", "Arcilla", "DISPONIBLE", 4),
                new RecintoEntity("5", "Cancha de Tenis 2", "Arcilla", "NO_DISPONIBLE", 4),
                new RecintoEntity("6", "Piscina Olímpica", "50 metros", "DISPONIBLE", 10),
                new RecintoEntity("7", "Piscina Semi-olímpica", "25 metros", "DISPONIBLE", 8),
                new RecintoEntity("8", "Sala de Musculación", "Pesas y máquinas", "DISPONIBLE", 16),
                new RecintoEntity("9", "Cancha de Vóleibol", "Interior", "DISPONIBLE", 12),
                new RecintoEntity("10", "Trote Exterior", "Circuito perimetral", "DISPONIBLE", 20),
                new RecintoEntity("11", "Sala de Yoga/Pilates", "Espacio zen", "DISPONIBLE", 10),
                new RecintoEntity("12", "Cancha de Handball", "Interior", "DISPONIBLE", 14),
                new RecintoEntity("13", "Zona de Calistenia", "Barras exteriores", "DISPONIBLE", 10),
                new RecintoEntity("14", "Sala de Boxeo", "Sacos y ring", "DISPONIBLE", 8)
        ));
    }
}