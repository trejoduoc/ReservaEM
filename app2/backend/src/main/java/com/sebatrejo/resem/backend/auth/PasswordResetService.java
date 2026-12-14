package com.sebatrejo.resem.backend.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.net.URLEncoder;

@Service
public class PasswordResetService {
    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    public static final String MENSAJE_SOLICITUD =
            "Si la cuenta existe y la recuperación por correo está habilitada, recibirás un enlace.";

    private final UsuarioRepository usuarios;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final boolean emailEnabled;
    private final String sender;
    private final String deepLink;
    private final long tokenTtlMs;

    public PasswordResetService(
            UsuarioRepository usuarios,
            PasswordResetTokenRepository tokens,
            PasswordEncoder passwordEncoder,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.password-reset.email-enabled:false}") boolean emailEnabled,
            @Value("${app.password-reset.sender:}") String sender,
            @Value("${app.password-reset.deep-link:resem://password-reset}") String deepLink,
            @Value("${app.password-reset.token-ttl-ms:900000}") long tokenTtlMs,
            @Value("${spring.mail.host:}") String mailHost
    ) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.emailEnabled = emailEnabled;
        this.sender = sender;
        this.deepLink = deepLink;
        this.tokenTtlMs = tokenTtlMs;
        if (emailEnabled && (sender.isBlank() || mailHost.isBlank() || this.mailSender == null)) {
            throw new IllegalStateException("Configura MAIL_HOST y MAIL_FROM antes de habilitar recuperación por correo.");
        }
        if (!emailEnabled) {
            LOGGER.info("La recuperación de contraseña por correo está deshabilitada por configuración.");
        }
    }

    @Transactional
    public void solicitar(String correo) {
        if (!emailEnabled) return;
        Optional<UsuarioEntity> cuenta = usuarios.findByCorreoIgnoreCase(correo.trim().toLowerCase(Locale.ROOT));
        if (cuenta.isEmpty()) return;

        UsuarioEntity usuario = cuenta.get();
        Instant ahora = Instant.now();
        if (tokens.findFirstByUsuarioIdAndExpiraEnAfter(usuario.getId(), ahora).isPresent()) return;

        tokens.deleteAllByUsuarioId(usuario.getId());
        String token = crearToken();
        PasswordResetTokenEntity guardado = tokens.save(new PasswordResetTokenEntity(
                hashToken(token),
                usuario.getId(),
                ahora.plusMillis(tokenTtlMs)
        ));

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(sender);
        mensaje.setTo(usuario.getCorreo());
        mensaje.setSubject("Restablecer contraseña de ReSEM");
        mensaje.setText("Solicitaste restablecer tu contraseña. Abre este enlace dentro de 15 minutos:\n\n"
                + crearEnlace(token)
                + "\n\nSi no solicitaste el cambio, ignora este correo.");
        try {
            mailSender.send(mensaje);
        } catch (MailException error) {
            tokens.delete(guardado);
            LOGGER.error("No se pudo enviar el correo de recuperación; no se emitió un enlace utilizable.");
        }
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void restablecer(RestablecerPasswordRequest request) {
        String password = request.password();
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña excede el límite seguro.");
        }

        PasswordResetTokenEntity token = tokens.findById(hashToken(request.token())).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace de recuperación no es válido o expiró."));
        if (!token.getExpiraEn().isAfter(Instant.now())) {
            tokens.delete(token);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace de recuperación no es válido o expiró.");
        }

        UsuarioEntity usuario = usuarios.findById(token.getUsuarioId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace de recuperación no es válido o expiró."));
        usuario.setPasswordHash(passwordEncoder.encode(password));
        usuario.invalidarSesiones();
        usuarios.save(usuario);
        tokens.deleteAllByUsuarioId(usuario.getId());
    }

    static String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 no está disponible.", error);
        }
    }

    private String crearToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String crearEnlace(String token) {
        String separator = deepLink.contains("?") ? "&" : "?";
        return deepLink + separator + "token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
    }
}