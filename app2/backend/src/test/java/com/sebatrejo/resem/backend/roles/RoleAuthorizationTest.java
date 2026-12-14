package com.sebatrejo.resem.backend.roles;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sebatrejo.resem.backend.auth.UsuarioEntity;
import com.sebatrejo.resem.backend.auth.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:role-authorization;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "app.jwt.secret=test-secret-that-is-long-enough-for-hmac-sha-256",
        "app.bootstrap-admin.email=admin-roles@example.com",
        "app.bootstrap-admin.password=AdminPassword123!"
})
@AutoConfigureMockMvc
class RoleAuthorizationTest {
    private static final String PASSWORD = "RolePassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void encargadoCanChangeOnlyAssignedVenue() throws Exception {
        String adminToken = iniciarSesion("admin-roles@example.com", "AdminPassword123!");
        String encargadoId = crearUsuario("ENCARGADO_RECINTO");
        String encargadoToken = iniciarSesion(correoDe(encargadoId), PASSWORD);

        mockMvc.perform(put("/api/v1/recintos/1/encargado")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"" + encargadoId + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/recintos")
                        .header("Authorization", "Bearer " + encargadoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is("1")));

        mockMvc.perform(get("/api/v1/recintos/1/disponibilidad")
                        .queryParam("fecha", "20/12/2026")
                        .header("Authorization", "Bearer " + encargadoToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/recintos/2/disponibilidad")
                        .queryParam("fecha", "20/12/2026")
                        .header("Authorization", "Bearer " + encargadoToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/recintos/1/estado")
                        .header("Authorization", "Bearer " + encargadoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"MANTENCION\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/recintos/2/estado")
                        .header("Authorization", "Bearer " + encargadoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"DISPONIBLE\"}"))
                .andExpect(status().isForbidden());

        String fechaFutura = LocalDate.now().plusDays(30).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + encargadoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recintoId\":\"1\",\"fecha\":\"" + fechaFutura
                                + "\",\"hora\":\"08:00 - 09:00\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void supervisorCanReadReservationsButCannotMutate() throws Exception {
        String supervisorId = crearUsuario("SUPERVISOR");
        String supervisorToken = iniciarSesion(correoDe(supervisorId), PASSWORD);
        String alumnoToken = registrarAlumno();
        String fechaFutura = LocalDate.now().plusDays(30).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        String reserva = mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + alumnoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recintoId\":\"3\",\"fecha\":\"" + fechaFutura
                                + "\",\"hora\":\"08:00 - 09:00\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String reservaId = objectMapper.readTree(reserva).get("id").asText();

        mockMvc.perform(get("/api/v1/reservas")
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is(reservaId)));

        mockMvc.perform(get("/api/v1/reservas/{id}", reservaId)
                        .header("Authorization", "Bearer " + supervisorToken))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/reservas/{id}/estado", reservaId)
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/recintos/3/estado")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"MANTENCION\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recintoId\":\"4\",\"fecha\":\"" + fechaFutura
                                + "\",\"hora\":\"10:00 - 11:00\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatedUserCanUpdateOnlyTheirOwnProfile() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        String token = registrarAlumno();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol", is("ALUMNO")));

        mockMvc.perform(put("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Nombre actualizado\",\"rol\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre", is("Nombre actualizado")))
                .andExpect(jsonPath("$.rol", is("ALUMNO")));
    }

    @Test
    void passwordResetRequestDoesNotRevealWhetherEmailExists() throws Exception {
        String correoExistente = UUID.randomUUID() + "@alumno.example.com";
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Alumno\",\"correo\":\"" + correoExistente
                                + "\",\"password\":\"StudentPassword123!\"}"))
                .andExpect(status().isCreated());

        String respuestaExistente = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correoExistente + "\"}"))
                .andExpect(status().isAccepted())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String respuestaInexistente = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"no-existe@example.com\"}"))
                .andExpect(status().isAccepted())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertEquals(respuestaExistente, respuestaInexistente);
    }

    @Test
    void passwordResetRejectsUnknownToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"unknown-token\",\"password\":\"NewPassword123!\"}"))
                .andExpect(status().isBadRequest());
    }

    private String crearUsuario(String rol) {
        String id = UUID.randomUUID().toString();
        usuarios.save(new UsuarioEntity(
                id,
                correoDe(id),
                "Usuario de prueba",
                passwordEncoder.encode(PASSWORD),
                rol
        ));
        return id;
    }

    private String correoDe(String id) {
        return id + "@roles.example.com";
    }

    private String registrarAlumno() throws Exception {
        String correo = UUID.randomUUID() + "@alumno.example.com";
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Alumno\",\"correo\":\"" + correo
                                + "\",\"password\":\"StudentPassword123!\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    private String iniciarSesion(String correo, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("token").asText();
    }
}