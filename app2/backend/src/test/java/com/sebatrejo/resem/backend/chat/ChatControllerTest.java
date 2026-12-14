package com.sebatrejo.resem.backend.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:chat-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "app.jwt.secret=test-secret-that-is-long-enough-for-hmac-sha-256",
        "app.bootstrap-admin.email=chat-admin@example.com",
        "app.bootstrap-admin.password=ChatAdminPassword123!"
})
@AutoConfigureMockMvc
class ChatControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void messagesArePersistedAndVisibleOnlyToTheReservationOwnerAndAdmin() throws Exception {
        String ownerToken = register("chat-owner@example.com", "Dueño");
        String otherToken = register("chat-other@example.com", "Otro alumno");
        String adminToken = loginAdmin();
        String fecha = LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));
        String reservaId = createReservation(ownerToken, fecha);

        mockMvc.perform(post("/api/v1/reservas/{id}/mensajes", reservaId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"¿Está confirmada la cancha?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderName", is("Dueño")))
                .andExpect(jsonPath("$.body", is("¿Está confirmada la cancha?")));

        mockMvc.perform(get("/api/v1/reservas/{id}/mensajes", reservaId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        MvcResult ownerMessages = mockMvc.perform(get("/api/v1/reservas/{id}/mensajes", reservaId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].senderName", is("Dueño")))
                .andReturn();
        JsonNode messages = objectMapper.readTree(ownerMessages.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertEquals(1, messages.size());

        mockMvc.perform(get("/api/v1/mensajes/conversaciones")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ultimoMensaje", is("¿Está confirmada la cancha?")));
    }

    @Test
    void pendingAndApprovedReservationsFartherThanAWeekAllowChatForBothParticipants() throws Exception {
        String ownerToken = register("chat-window-owner@example.com", "Dueño ventana");
        String adminToken = loginAdmin();
        String fecha = LocalDate.now().plusDays(14).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"));
        String reservaId = createReservation(ownerToken, fecha);

        mockMvc.perform(get("/api/v1/mensajes/conversaciones")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado", is("PENDIENTE")));
        mockMvc.perform(get("/api/v1/mensajes/conversaciones")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado", is("PENDIENTE")));

        mockMvc.perform(post("/api/v1/reservas/{id}/mensajes", reservaId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Consulta sobre solicitud pendiente\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/reservas/{id}/mensajes", reservaId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"body\":\"Respuesta de administración\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/v1/reservas/{id}/estado", reservaId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/mensajes/conversaciones")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado", is("APROBADA")))
                .andExpect(jsonPath("$[0].ultimoMensaje", is("Respuesta de administración")));
        mockMvc.perform(get("/api/v1/mensajes/conversaciones")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado", is("APROBADA")));
    }

    private String register(String correo, String nombre) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s","correo":"%s","password":"Password123!"}
                                """.formatted(nombre, correo)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String loginAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"chat-admin@example.com\",\"password\":\"ChatAdminPassword123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String createReservation(String token, String fecha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recintoId":"1","fecha":"%s","hora":"12:00 - 13:00"}
                                """.formatted(fecha)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }
}