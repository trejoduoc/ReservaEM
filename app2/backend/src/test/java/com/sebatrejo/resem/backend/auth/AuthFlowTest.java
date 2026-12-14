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
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth-flow;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "app.environment=evaluation",
        "app.demo-users.enabled=true",
        "app.demo-users.password=only-for-tests-123",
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
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void protectedEndpointsRejectAnonymousRequests() throws Exception {
        mockMvc.perform(get("/api/v1/reservas"))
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
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + username + "\",\"password\":\"only-for-tests-123\"}"))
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