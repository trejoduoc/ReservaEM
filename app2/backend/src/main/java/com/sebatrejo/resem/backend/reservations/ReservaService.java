package com.sebatrejo.resem.backend.reservations;

import com.sebatrejo.resem.backend.auth.UsuarioEntity;
import com.sebatrejo.resem.backend.auth.UsuarioRepository;
import com.sebatrejo.resem.backend.recintos.RecintoEntity;
import com.sebatrejo.resem.backend.recintos.RecintoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.Instant;
import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.UUID;

@Service
public class ReservaService {
    private static final Set<String> ESTADOS_VALIDOS = Set.of("PENDIENTE", "APROBADA", "RECHAZADA");
    private static final Set<String> ESTADOS_ACTIVOS = Set.of("PENDIENTE", "APROBADA");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT);
    private static final ConcurrentHashMap<String, ReentrantLock> LOCKS = new ConcurrentHashMap<>();

    private final ReservaRepository repository;
    private final RecintoRepository recintos;
    private final UsuarioRepository usuarios;

    public ReservaService(ReservaRepository repository, RecintoRepository recintos, UsuarioRepository usuarios) {
        this.repository = repository;
        this.recintos = recintos;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> listar(String usuarioId, boolean puedeLeerTodas) {
        List<ReservaEntity> reservas = puedeLeerTodas
                ? repository.findAllByOrderByTimestampDesc()
                : repository.findAllByUsuarioIdOrderByTimestampDesc(usuarioId);
        return reservas.stream().map(ReservaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ReservaResponse obtener(String id, String usuarioId, boolean puedeLeerTodas) {
        ReservaEntity reserva = buscar(id);
        verificarPropietario(reserva, usuarioId, puedeLeerTodas);
        return ReservaResponse.from(reserva);
    }

    @Transactional
    public ReservaResponse crear(ReservaRequest request, String usuarioId) {
        LocalTime[] bloque = parsearBloque(request.hora());
        LocalDate fecha = parsearFecha(request.fecha());
        if (!LocalDateTime.of(fecha, bloque[0]).isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha y el horario deben ser futuros.");
        }
        String fechaCanonica = fecha.format(FORMATO_FECHA);

        String lockKey = request.recintoId() + "_" + fechaCanonica;
        ReentrantLock lock = LOCKS.computeIfAbsent(lockKey, key -> new ReentrantLock());
        lock.lock();
        try {
            RecintoEntity recinto = recintos.findById(request.recintoId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Recinto no encontrado."));
            if (!"DISPONIBLE".equals(recinto.getEstado())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El recinto no está disponible para reservas.");
            }
            UsuarioEntity usuario = usuarios.findById(usuarioId).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida."));
            List<ReservaEntity> reservasDelUsuario = repository.findAllByUsuarioIdAndRecintoIdAndFecha(
                    usuarioId, request.recintoId(), fechaCanonica
            );
            boolean yaReservado = reservasDelUsuario.stream()
                    .filter(reserva -> !"RECHAZADA".equals(reserva.getEstado()))
                    .anyMatch(reserva -> {
                LocalTime[] intervalo = parsearBloque(reserva.getHora());
                return intervalo[0].isBefore(bloque[1]) && bloque[0].isBefore(intervalo[1]);
            });
            if (yaReservado) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya tienes una reserva activa que se cruza con ese horario.");
            }
            verificarCupos(request.recintoId(), fechaCanonica, bloque, recinto.getCuposTotales(), null);
            ReservaEntity reserva = new ReservaEntity(
                    UUID.randomUUID().toString(), usuario.getId(), usuario.getNombre(), usuario.getCorreo(),
                    recinto.getId(), recinto.getNombre(), fechaCanonica, request.hora(), "PENDIENTE", Instant.now()
            );
            return ReservaResponse.from(repository.save(reserva));
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public ReservaResponse actualizarEstado(String id, String estado) {
        if (!ESTADOS_VALIDOS.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado de reserva no válido.");
        }
        ReservaEntity reserva = buscar(id);
        if (!"PENDIENTE".equals(reserva.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se pueden resolver solicitudes pendientes.");
        }
        if (ESTADOS_ACTIVOS.contains(estado)) {
            LocalTime[] bloque = parsearBloque(reserva.getHora());
            if ("APROBADA".equals(estado)
                    && !LocalDateTime.of(parsearFecha(reserva.getFecha()), bloque[0]).isAfter(LocalDateTime.now())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede aprobar una reserva vencida.");
            }
            ReentrantLock lock = LOCKS.computeIfAbsent(
                    reserva.getRecintoId() + "_" + reserva.getFecha(), key -> new ReentrantLock()
            );
            lock.lock();
            try {
                RecintoEntity recinto = recintos.findById(reserva.getRecintoId()).orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Recinto no encontrado."));
                if (!"DISPONIBLE".equals(recinto.getEstado())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "El recinto no está disponible.");
                }
                verificarCupos(reserva.getRecintoId(), reserva.getFecha(), bloque, recinto.getCuposTotales(), reserva.getId());
                reserva.setEstado(estado);
                return ReservaResponse.from(repository.save(reserva));
            } finally {
                lock.unlock();
            }
        }
        reserva.setEstado(estado);
        return ReservaResponse.from(repository.save(reserva));
    }

    @Transactional
    public void eliminar(String id, String usuarioId, boolean esAdmin) {
        ReservaEntity reserva = buscar(id);
        verificarPropietario(reserva, usuarioId, esAdmin);
        if (!ESTADOS_ACTIVOS.contains(reserva.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se pueden cancelar solicitudes pendientes o aprobadas.");
        }
        repository.delete(reserva);
    }

    private ReservaEntity buscar(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva no encontrada."));
    }

    private void verificarPropietario(ReservaEntity reserva, String usuarioId, boolean puedeLeerTodas) {
        if (!puedeLeerTodas && !reserva.getUsuarioId().equals(usuarioId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta reserva.");
        }
    }

    private void verificarCupos(String recintoId, String fecha, LocalTime[] solicitado, int capacidad, String excluirId) {
        List<ReservaEntity> reservasDelDia = repository.findAllByRecintoIdAndFecha(recintoId, fecha);
        for (LocalTime segmento = solicitado[0]; segmento.isBefore(solicitado[1]); segmento = segmento.plusMinutes(30)) {
            LocalTime finSegmento = segmento.plusMinutes(30);
            LocalTime inicioSegmento = segmento;
            long ocupados = reservasDelDia.stream()
                    .filter(reserva -> !"RECHAZADA".equals(reserva.getEstado()))
                    .filter(reserva -> !reserva.getId().equals(excluirId))
                    .filter(reserva -> {
                        LocalTime[] intervalo = parsearBloque(reserva.getHora());
                        return intervalo[0].isBefore(finSegmento) && inicioSegmento.isBefore(intervalo[1]);
                    })
                    .count();
            if (ocupados >= capacidad) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese horario ya no tiene cupos disponibles.");
            }
        }
    }

    private LocalTime[] parsearBloque(String hora) {
        String[] partes = hora.split("\\s+-\\s+");
        if (partes.length != 2) throw horarioNoValido();
        try {
            LocalTime inicio = LocalTime.parse(partes[0], DateTimeFormatter.ofPattern("H:mm"));
            LocalTime fin = LocalTime.parse(partes[1], DateTimeFormatter.ofPattern("H:mm"));
            if (inicio.getMinute() % 30 != 0 || !fin.equals(inicio.plusHours(1))
                    || inicio.isBefore(LocalTime.of(8, 0)) || fin.isAfter(LocalTime.of(20, 0))) {
                throw horarioNoValido();
            }
            return new LocalTime[]{inicio, fin};
        } catch (DateTimeParseException error) {
            throw horarioNoValido();
        }
    }

    private LocalDate parsearFecha(String fecha) {
        try {
            return LocalDate.parse(fecha);
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDate.parse(fecha, FORMATO_FECHA);
            } catch (DateTimeParseException error) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha no tiene un formato válido.");
            }
        }
    }

    private ResponseStatusException horarioNoValido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "El bloque horario no es válido.");
    }
}