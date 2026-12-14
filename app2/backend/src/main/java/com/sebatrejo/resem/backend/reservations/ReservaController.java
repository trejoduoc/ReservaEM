package com.sebatrejo.resem.backend.reservations;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ReservaController {
    private final ReservaService service;

    public ReservaController(ReservaService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/reservas")
    public List<ReservaResponse> listar(Authentication authentication) {
        return service.listar(usuarioId(authentication), puedeLeerTodas(authentication));
    }

    @GetMapping("/reservas/{id}")
    public ReservaResponse obtener(@PathVariable String id, Authentication authentication) {
        return service.obtener(id, usuarioId(authentication), puedeLeerTodas(authentication));
    }

    @PostMapping("/reservas")
    public ResponseEntity<ReservaResponse> crear(
            @Valid @RequestBody ReservaRequest request,
            Authentication authentication
    ) {
        if (!tieneRol(authentication, "ALUMNO")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo un alumno puede crear una reserva."
            );
        }
        ReservaResponse creada = service.crear(request, usuarioId(authentication));
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/reservas/{id}/estado")
    public ReservaResponse actualizarEstado(
            @PathVariable String id,
            @Valid @RequestBody ActualizarEstadoRequest request,
            Authentication authentication
    ) {
        if (!esAdmin(authentication)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Solo administración puede resolver solicitudes.");
        }
        return service.actualizarEstado(id, request.estado());
    }

    @DeleteMapping("/reservas/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id, Authentication authentication) {
        service.eliminar(id, usuarioId(authentication), esAdmin(authentication));
        return ResponseEntity.noContent().build();
    }

    private String usuarioId(Authentication authentication) {
        return authentication.getName();
    }

    private boolean esAdmin(Authentication authentication) {
        return tieneRol(authentication, "ADMIN");
    }

    private boolean puedeLeerTodas(Authentication authentication) {
        return esAdmin(authentication) || tieneRol(authentication, "SUPERVISOR");
    }

    private boolean tieneRol(Authentication authentication, String rol) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + rol));
    }
}

@RestControllerAdvice
class ReservaApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> handleValidation() {
        return ResponseEntity.badRequest().body(Map.of("error", "Faltan datos obligatorios."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException error) {
        String message = error.getReason() == null ? "Solicitud no válida." : error.getReason();
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("error", message));
    }
}