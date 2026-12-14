package com.sebatrejo.resem.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.UUID;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String correo;
    private final String password;

    public AdminBootstrap(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-admin.email:}") String correo,
            @Value("${app.bootstrap-admin.password:}") String password
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.correo = correo;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (correo.isBlank() && password.isBlank()) return;
        if (correo.isBlank() || password.length() < 8) {
            throw new IllegalStateException("Configura un correo y una contraseña de administrador de al menos 8 caracteres.");
        }
        String normalizedEmail = correo.trim().toLowerCase(Locale.ROOT);
        if (repository.findByCorreoIgnoreCase(normalizedEmail).isEmpty()) {
            repository.save(new UsuarioEntity(
                    UUID.randomUUID().toString(),
                    normalizedEmail,
                    "Administrador",
                    passwordEncoder.encode(password),
                    "ADMIN"
            ));
        }
    }
}