package com.sebatrejo.resem.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
public class DemoRoleUsersBootstrap implements ApplicationRunner {
    private static final Set<String> ALLOWED_ENVIRONMENTS = Set.of("development", "evaluation", "test");
    private static final List<DemoUser> DEMO_USERS = List.of(
            new DemoUser("encargado-demo@resem.local", "ENCARGADO_RECINTO", "ENCARGADO_RECINTO"),
            new DemoUser("supervisor-demo@resem.local", "SUPERVISOR", "SUPERVISOR")
    );

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final boolean resetExisting;
    private final String environment;
    private final String password;

    public DemoRoleUsersBootstrap(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo-role-users.enabled:false}") boolean enabled,
            @Value("${app.demo-role-users.reset-existing:false}") boolean resetExisting,
            @Value("${app.environment:production}") String environment,
            @Value("${app.demo-role-users.password:}") String password
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.resetExisting = resetExisting;
        this.environment = environment;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        if (!ALLOWED_ENVIRONMENTS.contains(environment.trim().toLowerCase(Locale.ROOT))) {
            throw new IllegalStateException(
                    "DEMO_ROLE_USERS_ENABLED solo puede activarse con APP_ENV=development, evaluation o test."
            );
        }
        if (password == null || password.isBlank() || password.length() < 8
                || password.length() > 72
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "DEMO_ROLE_USERS_PASSWORD debe tener entre 8 y 72 caracteres y no exceder 72 bytes UTF-8."
            );
        }
        for (DemoUser demoUser : DEMO_USERS) {
            var existing = repository.findByCorreoIgnoreCase(demoUser.correo());
            if (existing.isPresent()) {
                if (!resetExisting) continue;
                UsuarioEntity account = existing.get();
                if (!demoUser.rol().equals(account.getRol())) {
                    throw new IllegalStateException(
                            "No se puede restablecer la cuenta demo porque su rol no coincide con el rol esperado."
                    );
                }
                account.setPasswordHash(passwordEncoder.encode(password));
                account.invalidarSesiones();
                repository.save(account);
                continue;
            }
            repository.save(new UsuarioEntity(
                    UUID.randomUUID().toString(),
                    demoUser.correo(),
                    demoUser.nombre(),
                    passwordEncoder.encode(password),
                    demoUser.rol()
            ));
        }
    }

    private record DemoUser(String correo, String nombre, String rol) {
    }
}