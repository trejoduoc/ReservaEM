package com.sebatrejo.resem.backend.chat;

import com.sebatrejo.resem.backend.auth.UsuarioEntity;
import com.sebatrejo.resem.backend.auth.UsuarioRepository;
import com.sebatrejo.resem.backend.reservations.ReservaEntity;
import com.sebatrejo.resem.backend.reservations.ReservaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ChatService {
    private static final Set<String> ESTADOS_CHAT = Set.of("PENDIENTE", "APROBADA");
    private static final DateTimeFormatter FECHA_LEGACY = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final ReservaRepository reservas;
    private final MensajeRepository mensajes;
    private final UsuarioRepository usuarios;

    public ChatService(ReservaRepository reservas, MensajeRepository mensajes, UsuarioRepository usuarios) {
        this.reservas = reservas;
        this.mensajes = mensajes;
        this.usuarios = usuarios;
    }

    @Transactional
    public List<ConversacionResponse> listarConversaciones(String usuarioId, boolean esAdmin) {
        List<ReservaEntity> candidatas = esAdmin
                ? reservas.findAllByOrderByTimestampDesc()
                : reservas.findAllByUsuarioIdOrderByTimestampDesc(usuarioId);
        Instant ahora = Instant.now();
        return candidatas.stream().map(reserva -> {
                    if (mensajesExpirados(reserva, ahora)) mensajes.deleteAllByReservaId(reserva.getId());
                    if (!chatVigente(reserva, ahora)) return null;
                    String ultimo = mensajes.findFirstByReservaIdOrderByTimestampDesc(reserva.getId())
                            .map(MensajeEntity::getBody).orElse("");
                    return ConversacionResponse.from(reserva, ultimo);
                })
                .filter(conversacion -> conversacion != null)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MensajeResponse> listarMensajes(String reservaId, String usuarioId, boolean esAdmin) {
        ReservaEntity reserva = obtenerReserva(reservaId);
        verificarAcceso(reserva, usuarioId, esAdmin);
        verificarChatVigente(reserva);
        return mensajes.findAllByReservaIdOrderByTimestampAsc(reservaId).stream().map(MensajeResponse::from).toList();
    }

    @Transactional
    public MensajeResponse enviar(String reservaId, String texto, String usuarioId, boolean esAdmin) {
        ReservaEntity reserva = obtenerReserva(reservaId);
        verificarAcceso(reserva, usuarioId, esAdmin);
        verificarChatVigente(reserva);
        UsuarioEntity usuario = usuarios.findById(usuarioId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida."));
        MensajeEntity mensaje = mensajes.save(new MensajeEntity(
                UUID.randomUUID().toString(), reservaId, usuarioId, usuario.getNombre(), texto.trim(), Instant.now()
        ));
        return MensajeResponse.from(mensaje);
    }

    private ReservaEntity obtenerReserva(String id) {
        return reservas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva no encontrada."));
    }

    private void verificarAcceso(ReservaEntity reserva, String usuarioId, boolean esAdmin) {
        if (!esAdmin && !reserva.getUsuarioId().equals(usuarioId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta conversación.");
        }
    }

    private void verificarChatVigente(ReservaEntity reserva) {
        if (!chatVigente(reserva, Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "El chat de esta reserva ya no está disponible.");
        }
    }

    private boolean chatVigente(ReservaEntity reserva, Instant ahora) {
        if (!ESTADOS_CHAT.contains(reserva.getEstado())) return false;
        try {
            LocalDate fecha = parsearFecha(reserva.getFecha());
            LocalTime inicio = LocalTime.parse(reserva.getHora().split("\\s+-\\s+")[0], DateTimeFormatter.ofPattern("H:mm"));
            Instant inicioInstant = LocalDateTime.of(fecha, inicio).atZone(java.time.ZoneId.systemDefault()).toInstant();
            return inicioInstant.plus(java.time.Duration.ofHours(1)).isAfter(ahora);
        } catch (RuntimeException error) {
            return false;
        }
    }

    private boolean mensajesExpirados(ReservaEntity reserva, Instant ahora) {
        try {
            LocalDate fecha = parsearFecha(reserva.getFecha());
            LocalTime inicio = LocalTime.parse(reserva.getHora().split("\\s+-\\s+")[0], DateTimeFormatter.ofPattern("H:mm"));
            Instant fin = LocalDateTime.of(fecha, inicio).atZone(java.time.ZoneId.systemDefault()).toInstant()
                    .plus(java.time.Duration.ofDays(8));
            return !fin.isAfter(ahora);
        } catch (RuntimeException error) {
            return false;
        }
    }

    private LocalDate parsearFecha(String fecha) {
        try {
            return LocalDate.parse(fecha);
        } catch (DateTimeParseException ignored) {
            return LocalDate.parse(fecha, FECHA_LEGACY);
        }
    }
}