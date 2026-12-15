package com.sebatrejo.resem.backend.auth;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final Logger LOGGER = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final UsuarioRepository usuarios;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserDetailsService userDetailsService,
            UsuarioRepository usuarios
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                String token = header.substring(7);
                String usuarioId = jwtService.obtenerUsuarioId(token);
                int versionToken = jwtService.obtenerVersionCredenciales(token);
                UsuarioEntity cuenta = usuarios.findById(usuarioId).orElse(null);
                if (cuenta == null) {
                    logProfileRejection(request, "account-not-found");
                } else if (cuenta.getVersionCredenciales() != versionToken) {
                    logProfileRejection(request, "credential-version-mismatch");
                } else {
                    UserDetails usuario = userDetailsService.loadUserByUsername(usuarioId);
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            usuario, null, usuario.getAuthorities()
                    );
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (JwtException | IllegalArgumentException error) {
                logProfileRejection(request, error.getClass().getSimpleName());
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    private void logProfileRejection(HttpServletRequest request, String reason) {
        if ("/api/v1/auth/me".equals(request.getRequestURI())) {
            LOGGER.warn("JWT rejected for /api/v1/auth/me: {}", reason);
        }
    }
}