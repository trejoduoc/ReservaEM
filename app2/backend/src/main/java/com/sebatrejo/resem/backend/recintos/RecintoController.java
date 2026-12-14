package com.sebatrejo.resem.backend.recintos;

import jakarta.validation.Valid;
import com.sebatrejo.resem.backend.auth.UsuarioResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recintos")
public class RecintoController {
    private final RecintoService service;

    public RecintoController(RecintoService service) {
        this.service = service;
    }

    @GetMapping
    public List<RecintoResponse> listar(Authentication authentication) {
        return tieneRol(authentication, "ENCARGADO_RECINTO")
                ? service.listarAsignados(authentication.getName())
                : service.listar();
    }

    @GetMapping("/encargados")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UsuarioResponse> listarEncargados() {
        return service.listarEncargados();
    }

    @PutMapping("/{id}/encargado")
    @PreAuthorize("hasRole('ADMIN')")
    public RecintoResponse asignarEncargado(
            @PathVariable String id,
            @Valid @RequestBody AsignarEncargadoRequest request
    ) {
        return service.asignarEncargado(id, request.usuarioId());
    }

    @GetMapping("/{id}/disponibilidad")
    public List<DisponibilidadDiaResponse> consultarDisponibilidad(
            @PathVariable String id,
            @RequestParam("fecha") List<String> fechas,
            Authentication authentication
    ) {
        if (tieneRol(authentication, "ENCARGADO_RECINTO")) {
            service.verificarAsignacion(id, authentication.getName());
        }
        return service.consultarDisponibilidad(id, fechas);
    }

    @PutMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_RECINTO')")
    public RecintoResponse actualizarEstado(
            @PathVariable String id,
            @Valid @RequestBody EstadoRecintoRequest request,
            Authentication authentication
    ) {
        return service.actualizarEstado(
                id,
                request.estado(),
                authentication.getName(),
                tieneRol(authentication, "ADMIN")
        );
    }

    private boolean tieneRol(Authentication authentication, String rol) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + rol));
    }
}