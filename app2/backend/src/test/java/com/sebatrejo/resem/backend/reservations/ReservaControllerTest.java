package com.sebatrejo.resem.backend.reservations;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReservaControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void crudDeReservaCompleto() throws Exception {
        String response = mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usuarioId":"alumno-1",
                                  "usuarioNombre":"Alumno",
                                  "usuarioCorreo":"alumno@example.com",
                                  "recintoId":"cancha-1",
                                  "recintoNombre":"Cancha 1",
                                  "fecha":"2026-12-03",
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

        mockMvc.perform(get("/api/v1/reservas").param("usuarioId", "alumno-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id", is(id)));

        mockMvc.perform(put("/api/v1/reservas/{id}/estado", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("APROBADA")));

        mockMvc.perform(delete("/api/v1/reservas/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/reservas/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void rechazaUnaSolicitudSinDatosObligatorios() throws Exception {
        mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Faltan datos obligatorios.")));
    }
}