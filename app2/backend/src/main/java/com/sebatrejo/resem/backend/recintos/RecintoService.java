package com.sebatrejo.resem.backend.recintos;

import com.sebatrejo.resem.backend.reservations.ReservaEntity;
import com.sebatrejo.resem.backend.reservations.ReservaRepository;
import com.sebatrejo.resem.backend.auth.UsuarioEntity;
import com.sebatrejo.resem.backend.auth.UsuarioRepository;
import com.sebatrejo.resem.backend.auth.UsuarioResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class RecintoService {
    private static final Set<String> ESTADOS_VALIDOS = Set.of("DISPONIBLE", "MANTENCION", "NO_DISPONIBLE");

    private final RecintoRepository repository;
    private final ReservaRepository reservas;
    private final UsuarioRepository usuarios;

    public RecintoService(RecintoRepository repository, ReservaRepository reservas, UsuarioRepository usuarios) {
        this.repository = repository;
        this.reservas = reservas;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public List<RecintoResponse> listar() {
        return repository.findAllByOrderByNombreAsc().stream().map(RecintoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RecintoResponse> listarAsignados(String encargadoId) {
        return repository.findAllByEncargadoIdOrderByNombreAsc(encargadoId).stream()
                .map(RecintoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarEncargados() {
        return usuarios.findAllByRolOrderByNombreAsc("ENCARGADO_RECINTO").stream()
                .map(UsuarioResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public void verificarAsignacion(String recintoId, String encargadoId) {
        RecintoEntity recinto = buscarRecinto(recintoId);
        if (!encargadoId.equals(recinto.getEncargadoId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes consultar recintos que tienes asignados.");
        }
    }

    @Transactional
    public RecintoResponse asignarEncargado(String recintoId, String encargadoId) {
        RecintoEntity recinto = buscarRecinto(recintoId);
        UsuarioEntity encargado = usuarios.findById(encargadoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Encargado no encontrado."));
        if (!"ENCARGADO_RECINTO".equals(encargado.getRol())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El usuario seleccionado no tiene rol de encargado.");
        }
        recinto.setEncargadoId(encargado.getId());
        return RecintoResponse.from(repository.save(recinto));
    }

    @Transactional(readOnly = true)
    public List<DisponibilidadDiaResponse> consultarDisponibilidad(String recintoId, List<String> fechas) {
        RecintoEntity recinto = repository.findById(recintoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Recinto no encontrado."));
        return fechas.stream().distinct().map(fecha -> disponibilidadDelDia(recinto, fecha)).toList();
    }

    @Transactional
    public RecintoResponse actualizarEstado(String id, String estado, String usuarioId, boolean esAdmin) {
        if (!ESTADOS_VALIDOS.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado de recinto no válido.");
        }
        RecintoEntity recinto = buscarRecinto(id);
        if (!esAdmin && !usuarioId.equals(recinto.getEncargadoId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes administrar los recintos que tienes asignados.");
        }
        recinto.setEstado(estado);
        return RecintoResponse.from(repository.save(recinto));
    }

    private RecintoEntity buscarRecinto(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Recinto no encontrado."));
    }

    private DisponibilidadDiaResponse disponibilidadDelDia(RecintoEntity recinto, String fecha) {
        Map<String, Integer> cuposPorBloque = new LinkedHashMap<>();
        if (!"DISPONIBLE".equals(recinto.getEstado()) || recinto.getCuposTotales() <= 0) {
            return new DisponibilidadDiaResponse(fecha, "CERRADO", recinto.getCuposTotales(), cuposPorBloque);
        }
        LocalDate dia = parsearFecha(fecha);
        String fechaCanonica = dia.format(DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.ROOT));
        List<ReservaEntity> reservasDelDia = reservas.findAllByRecintoIdAndFecha(recinto.getId(), fechaCanonica);
        LocalDateTime ahora = LocalDateTime.now();
        boolean hayHorarioFuturo = false;
        boolean hayCupos = false;
        boolean tieneReservas = false;
        for (int minuto = 8 * 60; minuto <= 19 * 60; minuto += 30) {
            LocalTime inicio = LocalTime.of(minuto / 60, minuto % 60);
            LocalTime fin = inicio.plusHours(1);
            if (!LocalDateTime.of(dia, inicio).isAfter(ahora)) continue;
            hayHorarioFuturo = true;
            String bloque = inicio.format(DateTimeFormatter.ofPattern("H:mm")) + " - "
                    + fin.format(DateTimeFormatter.ofPattern("H:mm"));
            int ocupados = 0;
            for (ReservaEntity reserva : reservasDelDia) {
                if ("RECHAZADA".equals(reserva.getEstado())) continue;
                LocalTime[] intervalo = parsearBloque(reserva.getHora());
                if (intervalo[0].isBefore(fin) && inicio.isBefore(intervalo[1])) ocupados++;
            }
            int disponibles = Math.max(recinto.getCuposTotales() - ocupados, 0);
            cuposPorBloque.put(bloque, disponibles);
            hayCupos |= disponibles > 0;
            tieneReservas |= ocupados > 0;
        }
        String estado = !hayHorarioFuturo ? "SIN_HORARIOS"
                : !hayCupos ? "COMPLETO"
                : tieneReservas ? "PARCIAL" : "DISPONIBLE";
        return new DisponibilidadDiaResponse(fecha, estado, recinto.getCuposTotales(), cuposPorBloque);
    }

    private LocalDate parsearFecha(String fecha) {
        try {
            return LocalDate.parse(fecha);
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDate.parse(fecha, DateTimeFormatter.ofPattern("dd/MM/uuuu"));
            } catch (DateTimeParseException error) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha no tiene un formato válido.");
            }
        }
    }

    private LocalTime[] parsearBloque(String hora) {
        String[] partes = hora.split("\\s+-\\s+");
        try {
            if (partes.length != 2) throw new DateTimeParseException("Bloque inválido", hora, 0);
            return new LocalTime[]{
                    LocalTime.parse(partes[0], DateTimeFormatter.ofPattern("H:mm")),
                    LocalTime.parse(partes[1], DateTimeFormatter.ofPattern("H:mm"))
            };
        } catch (DateTimeParseException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El bloque horario no es válido.");
        }
    }
}