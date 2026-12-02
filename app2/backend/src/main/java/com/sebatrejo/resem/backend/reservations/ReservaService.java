package com.sebatrejo.resem.backend.reservations;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ReservaService {
    private static final Set<String> ESTADOS_VALIDOS = Set.of("PENDIENTE", "APROBADA", "RECHAZADA");

    private final ReservaRepository repository;

    public ReservaService(ReservaRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> listar(String usuarioId) {
        List<ReservaEntity> reservas = usuarioId == null || usuarioId.isBlank()
                ? repository.findAll()
                : repository.findAllByUsuarioIdOrderByTimestampDesc(usuarioId);
        return reservas.stream().map(ReservaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ReservaResponse obtener(String id) {
        return ReservaResponse.from(buscar(id));
    }

    @Transactional
    public ReservaResponse crear(ReservaRequest request) {
        ReservaEntity reserva = new ReservaEntity(
                UUID.randomUUID().toString(),
                request.usuarioId(),
                request.usuarioNombre(),
                request.usuarioCorreo(),
                request.recintoId(),
                request.recintoNombre(),
                request.fecha(),
                request.hora(),
                "PENDIENTE",
                Instant.now()
        );
        return ReservaResponse.from(repository.save(reserva));
    }

    @Transactional
    public ReservaResponse actualizarEstado(String id, String estado) {
        if (!ESTADOS_VALIDOS.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado de reserva no válido.");
        }
        ReservaEntity reserva = buscar(id);
        reserva.setEstado(estado);
        return ReservaResponse.from(repository.save(reserva));
    }

    @Transactional
    public void eliminar(String id) {
        repository.delete(buscar(id));
    }

    private ReservaEntity buscar(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva no encontrada."));
    }
}