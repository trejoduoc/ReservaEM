package com.sebatrejo.resem.backend.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
        "app.environment=evaluation",
        "app.demo-users.enabled=true",
        "app.demo-users.password=only-for-tests-123",
        "app.demo-role-users.enabled=true",
        "app.demo-role-users.password=only-for-tests-123",
        "app.jwt.secret=test-secret-that-is-long-enough-for-hmac-sha-256"
})
@AutoConfigureMockMvc
class AuthFlowTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DemoUsersBootstrap demoUsersBootstrap;

    @Autowired
    private DemoRoleUsersBootstrap demoRoleUsersBootstrap;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void protectedEndpointsRejectAnonymousRequests() throws Exception {
        mockMvc.perform(get("/api/v1/reservas"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginTokenCanReadAuthenticatedProfile() throws Exception {
        String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "correo":"alumno",
                                  "password":"only-for-tests-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String token = objectMapper.readTree(loginResponse).get("token").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol", is("ALUMNO")));
    }

    @Test
    void invalidBearerTokenCannotReadAuthenticatedProfile() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer invalid-test-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredJwtCannotReadAuthenticatedProfile() throws Exception {
        UsuarioEntity alumno = usuarioRepository.findByCorreoIgnoreCase("alumno@resem.local").orElseThrow();
        String expiredToken = new JwtService(
                "test-secret-that-is-long-enough-for-hmac-sha-256",
                -60_000L
        ).crearToken(alumno);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationCreatesAlumnoAndReturnsJwt() throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre":"Alumno de prueba",
                                  "correo":"alumno-auth@example.com",
                                  "password":"Password123!",
                                  "rol":"ADMIN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.rol", is("ALUMNO")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode session = objectMapper.readTree(response);
        org.junit.jupiter.api.Assertions.assertFalse(session.get("token").asText().isBlank());
    }

    @Test
    void demoAccountsCanLoginWithUsername() throws Exception {
        iniciarSesion("admin", "ADMIN");
        for (String username : List.of("alumno", "alumno1", "alumno2", "alumno3")) {
            iniciarSesion(username, "ALUMNO");
        }
        iniciarSesion("encargado", "ENCARGADO_RECINTO");
        iniciarSesion("supervisor", "SUPERVISOR");
    }

    @Test
    void requestedRoleDemoAccountsHaveExactNamesAndDoNotOverwriteExistingUsers() throws Exception {
        for (String[] account : List.of(
                new String[]{"encargado-demo", "encargado-demo@resem.local", "ENCARGADO_RECINTO"},
                new String[]{"supervisor-demo", "supervisor-demo@resem.local", "SUPERVISOR"}
        )) {
            UsuarioEntity usuario = usuarioRepository.findByCorreoIgnoreCase(account[1]).orElseThrow();
            assertEquals(account[2], usuario.getNombre());
            assertEquals(account[2], usuario.getRol());
            assertTrue(passwordEncoder.matches("only-for-tests-123", usuario.getPasswordHash()));
            iniciarSesion(account[0], account[2]);
        }

        UsuarioEntity encargado = usuarioRepository.findByCorreoIgnoreCase("encargado-demo@resem.local").orElseThrow();
        usuarioRepository.save(new UsuarioEntity(
                encargado.getId(), encargado.getCorreo(), "Nombre preservado", "hash-preservado", encargado.getRol()
        ));
        demoRoleUsersBootstrap.run(null);

        UsuarioEntity preserved = usuarioRepository.findByCorreoIgnoreCase("encargado-demo@resem.local").orElseThrow();
        assertEquals("Nombre preservado", preserved.getNombre());
        assertEquals("hash-preservado", preserved.getPasswordHash());
    }

    @Test
    void roleDemoSeedRejectsProductionEnvironment() {
        DemoRoleUsersBootstrap productionSeed = new DemoRoleUsersBootstrap(
                usuarioRepository, passwordEncoder, true, false, "production", "only-for-tests-123"
        );

        assertThrows(IllegalStateException.class, () -> productionSeed.run(null));
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void explicitRoleDemoPasswordResetUpdatesOnlyTheExpectedAccountsAndAllowsLogin() throws Exception {
        String resetPassword = "role-demo-reset-123";
        for (String correo : List.of("encargado-demo@resem.local", "supervisor-demo@resem.local")) {
            UsuarioEntity account = usuarioRepository.findByCorreoIgnoreCase(correo).orElseThrow();
            account.setPasswordHash(passwordEncoder.encode("obsolete-role-demo-password"));
            usuarioRepository.save(account);
        }

        DemoRoleUsersBootstrap resetSeed = new DemoRoleUsersBootstrap(
                usuarioRepository, passwordEncoder, true, true, "evaluation", resetPassword
        );
        resetSeed.run(null);

        for (String[] account : List.of(
                new String[]{"encargado-demo", "encargado-demo@resem.local", "ENCARGADO_RECINTO"},
                new String[]{"supervisor-demo", "supervisor-demo@resem.local", "SUPERVISOR"}
        )) {
            UsuarioEntity updated = usuarioRepository.findByCorreoIgnoreCase(account[1]).orElseThrow();
            assertEquals(account[2], updated.getRol());
            assertTrue(passwordEncoder.matches(resetPassword, updated.getPasswordHash()));
            assertFalse(passwordEncoder.matches("obsolete-role-demo-password", updated.getPasswordHash()));
            assertEquals(1, updated.getVersionCredenciales());
            iniciarSesion(account[0], account[2], resetPassword);
        }
    }

    @Test
    void reseedingExistingDemoAccountRotatesPasswordFromConfiguration() throws Exception {
        UsuarioEntity admin = usuarioRepository.findByCorreoIgnoreCase("admin@resem.local").orElseThrow();
        usuarioRepository.save(new UsuarioEntity(
                admin.getId(),
                admin.getCorreo(),
                admin.getNombre(),
                passwordEncoder.encode("obsolete-test-password"),
                admin.getRol()
        ));

        demoUsersBootstrap.run(null);

        iniciarSesion("admin", "ADMIN");
    }

    private void iniciarSesion(String username, String role) throws Exception {
        iniciarSesion(username, role, "only-for-tests-123");
    }

    private void iniciarSesion(String username, String role, String password) throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol", is(role)));
    }

    @Test
    void loginRejectsIncorrectPasswords() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"no-existe@example.com\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized());
    }
}