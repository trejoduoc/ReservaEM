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
public class DemoUsersBootstrap implements ApplicationRunner {
    private static final Set<String> ALLOWED_ENVIRONMENTS = Set.of("development", "evaluation", "test");
    private static final List<DemoUser> DEMO_USERS = List.of(
            new DemoUser("admin", "Administrador Demo", "ADMIN"),
            new DemoUser("alumno", "Alumno Demo", "ALUMNO"),
            new DemoUser("alumno1", "Alumno 1", "ALUMNO"),
            new DemoUser("alumno2", "Alumno 2", "ALUMNO"),
            new DemoUser("alumno3", "Alumno 3", "ALUMNO"),
            new DemoUser("encargado", "Encargado Demo", "ENCARGADO_RECINTO"),
            new DemoUser("supervisor", "Supervisor Demo", "SUPERVISOR")
    );

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final String environment;
    private final String demoPassword;

    public DemoUsersBootstrap(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo-users.enabled:false}") boolean enabled,
            @Value("${app.environment:production}") String environment,
            @Value("${app.demo-users.password:}") String demoPassword
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.environment = environment;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        if (!ALLOWED_ENVIRONMENTS.contains(environment.trim().toLowerCase(Locale.ROOT))) {
            throw new IllegalStateException(
                    "DEMO_USERS_ENABLED solo puede activarse con APP_ENV=development, evaluation o test."
            );
        }
        if (demoPassword == null || demoPassword.isBlank() || demoPassword.length() < 8
                || demoPassword.length() > 72
                || demoPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "DEMO_USERS_PASSWORD debe tener entre 8 y 72 caracteres y no exceder 72 bytes UTF-8."
            );
        }
        for (DemoUser demoUser : DEMO_USERS) {
            String correo = demoUser.username() + "@resem.local";
            UsuarioEntity usuario = repository.findByCorreoIgnoreCase(correo).orElseGet(() -> new UsuarioEntity(
                    UUID.randomUUID().toString(),
                    correo,
                    demoUser.nombre(),
                    "",
                    demoUser.rol()
            ));
            usuario = new UsuarioEntity(
                    usuario.getId(),
                    usuario.getCorreo(),
                    usuario.getNombre(),
                    passwordEncoder.encode(demoPassword),
                    usuario.getRol()
            );
            repository.save(usuario);
        }
    }

    private record DemoUser(String username, String nombre, String rol) {
    }
}