package com.sebatrejo.resem.backend.chat;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ChatController {
    private final ChatService service;

    public ChatController(ChatService service) {
        this.service = service;
    }

    @GetMapping("/mensajes/conversaciones")
    public List<ConversacionResponse> listarConversaciones(Authentication authentication) {
        return service.listarConversaciones(usuarioId(authentication), esAdmin(authentication));
    }

    @GetMapping("/reservas/{reservaId}/mensajes")
    public List<MensajeResponse> listarMensajes(@PathVariable String reservaId, Authentication authentication) {
        return service.listarMensajes(reservaId, usuarioId(authentication), esAdmin(authentication));
    }

    @PostMapping("/reservas/{reservaId}/mensajes")
    @ResponseStatus(HttpStatus.CREATED)
    public MensajeResponse enviar(
            @PathVariable String reservaId,
            @Valid @RequestBody CrearMensajeRequest request,
            Authentication authentication
    ) {
        return service.enviar(reservaId, request.body(), usuarioId(authentication), esAdmin(authentication));
    }

    private String usuarioId(Authentication authentication) {
        return authentication.getName();
    }

    private boolean esAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
}