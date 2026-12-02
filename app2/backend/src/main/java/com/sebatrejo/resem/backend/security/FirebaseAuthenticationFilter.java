package com.sebatrejo.resem.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;

@Component
public class FirebaseAuthenticationFilter extends OncePerRequestFilter {

    private final FirebaseAuth firebaseAuth;
    private final Firestore firestore;
    private final ObjectMapper objectMapper;

    public FirebaseAuthenticationFilter(FirebaseAuth firebaseAuth, Firestore firestore, ObjectMapper objectMapper) {
        this.firebaseAuth = firebaseAuth;
        this.firestore = firestore;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/") || "/api/health".equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            writeError(response, HttpStatus.UNAUTHORIZED, "Se requiere un token Firebase Bearer válido.");
            return;
        }

        String idToken = header.substring(7).trim();
        if (idToken.isEmpty()) {
            writeError(response, HttpStatus.UNAUTHORIZED, "Se requiere un token Firebase Bearer válido.");
            return;
        }

        try {
            FirebaseToken decodedToken = firebaseAuth.verifyIdToken(idToken, true);
            DocumentSnapshot profile = firestore.collection("users")
                    .document(decodedToken.getUid())
                    .get()
                    .get();
            if (!profile.exists()) {
                writeError(response, HttpStatus.FORBIDDEN, "El usuario no tiene un perfil registrado en Firestore.");
                return;
            }

            String role = profile.getString("role");
            if (role == null || role.isBlank()) {
                role = profile.getString("rol");
            }
            if (role == null || role.isBlank()) {
                role = "ALUMNO";
            }
            role = role.toUpperCase(Locale.ROOT);
            if (!"ADMIN".equals(role) && !"ALUMNO".equals(role)) {
                writeError(response, HttpStatus.FORBIDDEN, "El perfil no tiene un rol permitido.");
                return;
            }

            String nombre = firstNonBlank(profile.getString("nombre"), profile.getString("name"), "Usuario");
            String correo = firstNonBlank(profile.getString("correo"), profile.getString("email"), decodedToken.getEmail(), "");
            AuthenticatedUser user = new AuthenticatedUser(decodedToken.getUid(), nombre, correo, role);
            var authentication = new UsernamePasswordAuthenticationToken(
                    user,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + role))
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (FirebaseAuthException exception) {
            writeError(response, HttpStatus.UNAUTHORIZED, "El token Firebase no es válido o fue revocado.");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            writeError(response, HttpStatus.SERVICE_UNAVAILABLE, "No fue posible verificar la identidad ahora.");
        } catch (ExecutionException exception) {
            writeError(response, HttpStatus.SERVICE_UNAVAILABLE, "No fue posible consultar el perfil en Firestore.");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), Map.of("status", status.value(), "message", message));
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}