package com.sebatrejo.resem.backend.reservations;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sebatrejo.resem.backend.auth.UsuarioEntity;
import com.sebatrejo.resem.backend.auth.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reservas-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "app.jwt.secret=test-secret-that-is-long-enough-for-hmac-sha-256",
        "app.bootstrap-admin.email=admin-reservas@example.com",
        "app.bootstrap-admin.password=AdminPassword123!"
})
@AutoConfigureMockMvc
class ReservaControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ReservaRepository reservas;

    @Autowired
    private UsuarioRepository usuarios;

    @Test
    void crudDeReservaCompleto() throws Exception {
        String alumnoToken = registrar("alumno-reserva@example.com", "Alumno");
        String adminToken = iniciarSesionAdmin();
        String response = mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + alumnoToken)
                        .content("""
                                {
                                  "recintoId":"1",
                                  "fecha":"03/01/2027",
                                  "hora":"08:00 - 09:00"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado", is("PENDIENTE")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode creada = objectMapper.readTree(response);
        String id = creada.get("id").asText();

        mockMvc.perform(get("/api/v1/reservas")
                        .header("Authorization", "Bearer " + alumnoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id", is(id)));

        mockMvc.perform(put("/api/v1/reservas/{id}/estado", id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("APROBADA")));

        mockMvc.perform(delete("/api/v1/reservas/{id}", id)
                        .header("Authorization", "Bearer " + alumnoToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/reservas/{id}", id)
                        .header("Authorization", "Bearer " + alumnoToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void rechazaUnaSolicitudSinDatosObligatorios() throws Exception {
        String token = registrar("alumno-invalido@example.com", "Alumno");
        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Faltan datos obligatorios.")));
    }

    @Test
    void studentsCannotReadAnotherUsersReservationOrResolveIt() throws Exception {
        String ownerToken = registrar("owner-reserva@example.com", "Dueño");
        String otherToken = registrar("other-reserva@example.com", "Otro alumno");
        String id = crearReserva(ownerToken, "02/01/2099", "11:00 - 12:00");

        mockMvc.perform(get("/api/v1/reservas/{id}", id)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/reservas/{id}/estado", id)
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/reservas/{id}/estado", id)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void reservationsCannotExceedVenueCapacityAndAvailabilityEndpointReportsRemainingCupos() throws Exception {
        String firstToken = "";
        for (int index = 0; index < 12; index++) {
            String token = registrar("capacity-%d@example.com".formatted(index), "Alumno %d".formatted(index));
            if (index == 0) firstToken = token;
            crearReserva(token, "01/01/2099", "12:30 - 13:30");
        }
        String nextToken = registrar("capacity-extra@example.com", "Alumno extra");
        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + nextToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recintoId":"1","fecha":"01/01/2099","hora":"12:30 - 13:30"}
                                """))
                .andExpect(status().isConflict());

        MvcResult availability = mockMvc.perform(get("/api/v1/recintos/1/disponibilidad")
                        .param("fecha", "01/01/2099")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode slots = objectMapper.readTree(availability.getResponse().getContentAsString())
                .get(0).get("cuposPorBloque");
        org.junit.jupiter.api.Assertions.assertEquals(0, slots.get("12:30 - 13:30").asInt());
    }

    @Test
    void expiredPendingReservationCannotBeApproved() throws Exception {
        String ownerId = UUID.randomUUID().toString();
        String ownerEmail = "expired-%s@example.com".formatted(ownerId);
        usuarios.save(new UsuarioEntity(ownerId, ownerEmail, "Alumno vencido", "unused-test-hash", "ALUMNO"));
        String fechaVencida = LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));
        String reservationId = UUID.randomUUID().toString();
        reservas.save(new ReservaEntity(
                reservationId,
                ownerId,
                "Alumno vencido",
                ownerEmail,
                "1",
                "Cancha de Fútbol 1",
                fechaVencida,
                "12:00 - 13:00",
                "PENDIENTE",
                Instant.now()
        ));

        mockMvc.perform(put("/api/v1/reservas/{id}/estado", reservationId)
                        .header("Authorization", "Bearer " + iniciarSesionAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void onlyAdminCanChangeVenueStateAndUnavailableVenuesRejectBookings() throws Exception {
        String studentToken = registrar("venue-state-%s@example.com".formatted(UUID.randomUUID()), "Alumno");
        String adminToken = iniciarSesionAdmin();
        String fecha = LocalDate.now().plusDays(3).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));

        mockMvc.perform(put("/api/v1/recintos/1/estado")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"MANTENCION\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/recintos/1/estado")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"MANTENCION\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("MANTENCION")));

        try {
            mockMvc.perform(post("/api/v1/reservas")
                            .header("Authorization", "Bearer " + studentToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"recintoId":"1","fecha":"%s","hora":"12:00 - 13:00"}
                                    """.formatted(fecha)))
                    .andExpect(status().isConflict());

            mockMvc.perform(get("/api/v1/recintos/1/disponibilidad")
                            .param("fecha", fecha)
                            .header("Authorization", "Bearer " + studentToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].estado", is("CERRADO")));
        } finally {
            mockMvc.perform(put("/api/v1/recintos/1/estado")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"estado\":\"DISPONIBLE\"}"))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void rejectionAndCancellationReleaseReservationCapacity() throws Exception {
        String adminToken = iniciarSesionAdmin();
        String fecha = LocalDate.now().plusDays(4).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));
        String rejectedOwnerToken = registrar("reject-release@example.com", "Alumno rechazo");
        String rejectedId = crearReserva(rejectedOwnerToken, fecha, "12:00 - 13:00");

        mockMvc.perform(put("/api/v1/reservas/{id}/estado", rejectedId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"RECHAZADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("RECHAZADA")));

        String cancellationOwnerToken = registrar("cancel-release@example.com", "Alumno cancelación");
        String cancellationId = crearReserva(cancellationOwnerToken, fecha, "12:00 - 13:00");
        mockMvc.perform(delete("/api/v1/reservas/{id}", cancellationId)
                        .header("Authorization", "Bearer " + cancellationOwnerToken))
                .andExpect(status().isNoContent());

        String nextOwnerToken = registrar("reuse-release@example.com", "Alumno siguiente");
        crearReserva(nextOwnerToken, fecha, "12:00 - 13:00");
    }

    @Test
    void studentCannotCreateOverlappingActiveReservations() throws Exception {
        String studentToken = registrar("overlap-%s@example.com".formatted(UUID.randomUUID()), "Alumno solapamiento");
        String fecha = LocalDate.now().plusDays(5).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));
        crearReserva(studentToken, fecha, "12:00 - 13:00");

        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recintoId":"1","fecha":"%s","hora":"12:30 - 13:30"}
                                """.formatted(fecha)))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownReservationStatesConservativelyConsumeCapacity() throws Exception {
        String fecha = LocalDate.now().plusDays(1_000 + Math.abs(UUID.randomUUID().hashCode() % 3_650))
                .format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));
        List<UsuarioEntity> owners = new ArrayList<>();
        List<ReservaEntity> existingReservations = new ArrayList<>();
        for (int index = 0; index < 12; index++) {
            String id = UUID.randomUUID().toString();
            String email = "legacy-%s@example.com".formatted(id);
            owners.add(new UsuarioEntity(id, email, "Legacy %d".formatted(index), "unused-test-hash", "ALUMNO"));
            existingReservations.add(new ReservaEntity(
                    UUID.randomUUID().toString(),
                    id,
                    "Legacy %d".formatted(index),
                    email,
                    "1",
                    "Cancha de Fútbol 1",
                    fecha,
                    "12:00 - 13:00",
                    index == 0 ? "ESTADO_DESCONOCIDO" : "PENDIENTE",
                    Instant.now()
            ));
        }
        usuarios.saveAll(owners);
        reservas.saveAll(existingReservations);

        String token = registrar("unknown-state-%s@example.com".formatted(UUID.randomUUID()), "Alumno nuevo");
        MvcResult availability = mockMvc.perform(get("/api/v1/recintos/1/disponibilidad")
                        .param("fecha", fecha)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        MvcResult creation = mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recintoId":"1","fecha":"%s","hora":"12:00 - 13:00"}
                                """.formatted(fecha)))
                .andReturn();
        JsonNode slots = objectMapper.readTree(availability.getResponse().getContentAsString())
                .get(0).get("cuposPorBloque");

        assertAll(
                () -> assertEquals(0, slots.get("12:00 - 13:00").asInt()),
                () -> assertEquals(409, creation.getResponse().getStatus())
        );
    }

    private String registrar(String correo, String nombre) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s","correo":"%s","password":"Password123!"}
                                """.formatted(nombre, correo)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String iniciarSesionAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin-reservas@example.com\",\"password\":\"AdminPassword123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String crearReserva(String token, String fecha, String hora) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recintoId":"1","fecha":"%s","hora":"%s"}
                                """.formatted(fecha, hora)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}