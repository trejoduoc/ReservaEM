package com.sebatrejo.resem.backend.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest request) {
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        if (repository.findByCorreoIgnoreCase(correo).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
        }
        UsuarioEntity usuario = repository.save(new UsuarioEntity(
                UUID.randomUUID().toString(),
                correo,
                request.nombre().trim(),
                passwordEncoder.encode(request.password()),
                "ALUMNO"
        ));
        return crearSesion(usuario);
    }

    @Transactional(readOnly = true)
    public AuthResponse iniciarSesion(LoginRequest request) {
        UsuarioEntity usuario = repository.findByCorreoIgnoreCase(normalizarIdentificador(request.correo()))
                .filter(cuenta -> passwordEncoder.matches(request.password(), cuenta.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario/correo o contraseña incorrectos."));
        return crearSesion(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPerfil(String usuarioId) {
        return UsuarioResponse.from(buscarUsuario(usuarioId));
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(String usuarioId, ActualizarPerfilRequest request) {
        UsuarioEntity usuario = buscarUsuario(usuarioId);
        usuario.setNombre(request.nombre().trim());
        return UsuarioResponse.from(repository.save(usuario));
    }

    private String normalizarIdentificador(String identificador) {
        String normalizado = identificador.trim().toLowerCase(Locale.ROOT);
        return normalizado.contains("@") ? normalizado : normalizado + "@resem.local";
    }

    private UsuarioEntity buscarUsuario(String usuarioId) {
        return repository.findById(usuarioId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida."));
    }

    private AuthResponse crearSesion(UsuarioEntity usuario) {
        return new AuthResponse(jwtService.crearToken(usuario), UsuarioResponse.from(usuario));
    }
}