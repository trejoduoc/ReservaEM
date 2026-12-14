package com.sebatrejo.resem.backend.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:password-reset;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "app.jwt.secret=test-secret-that-is-long-enough-for-hmac-sha-256",
        "app.password-reset.email-enabled=true",
        "app.password-reset.sender=noreply@resem.local",
        "app.password-reset.deep-link=resem://password-reset",
        "spring.mail.host=smtp.test.local"
})
@AutoConfigureMockMvc
class PasswordResetFlowTest {
    private static final String PASSWORD = "StudentPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordResetTokenRepository tokens;


    @MockitoBean
    private JavaMailSender mailSender;

    @BeforeEach
    void limpiarEstadoDeCorreo() {
        reset(mailSender);
    }

    @Test
    void emailTokenChangesPasswordOnceAndCannotBeReused() throws Exception {
        String email = correoDePrueba();
        crearAlumno(email);
        String oldAccessToken = iniciarSesion(email, PASSWORD);

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());

        org.mockito.ArgumentCaptor<SimpleMailMessage> captor =
                org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        String token = extraerToken(captor.getValue().getText());

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"password\":\"NewPassword456!\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + email + "\",\"password\":\"NewPassword456!\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/reservas")
                        .header("Authorization", "Bearer " + oldAccessToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"password\":\"AnotherPassword789!\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidTokenIsRejectedAndExpiredTokenIsRemoved() throws Exception {
        String userId = crearAlumno(correoDePrueba());
        String rawToken = "expired-test-token";
        tokens.save(new PasswordResetTokenEntity(
                PasswordResetService.hashToken(rawToken),
                userId,
                Instant.now().minusSeconds(1)
        ));

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken + "\",\"password\":\"NewPassword456!\"}"))
                .andExpect(status().isBadRequest());
        org.junit.jupiter.api.Assertions.assertFalse(tokens.existsById(PasswordResetService.hashToken(rawToken)));
    }

    @Test
    void unknownEmailDoesNotSendMessage() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"unknown@example.com\"}"))
                .andExpect(status().isAccepted());

        verifyNoInteractions(mailSender);
    }

    @Test
    void failedEmailDeliveryLeavesNoUsableToken() throws Exception {
        String email = correoDePrueba();
        crearAlumno(email);
        doThrow(new MailSendException("test delivery failure"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());

        assertNotNull(usuarios.findByCorreoIgnoreCase(email).orElse(null));
        org.junit.jupiter.api.Assertions.assertEquals(0, tokens.count());
    }

    private String crearAlumno(String correo) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Alumno\",\"correo\":\"" + correo
                                + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response)
                .get("usuario")
                .get("id")
                .asText();
    }

    private String iniciarSesion(String correo, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    private String correoDePrueba() {
        return "alumno-" + UUID.randomUUID() + "@resem.local";
    }

    private String extraerToken(String body) {
        Matcher matcher = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(body);
        if (!matcher.find()) throw new AssertionError("El mensaje simulado no incluye un enlace de recuperación.");
        return matcher.group(1);
    }
}