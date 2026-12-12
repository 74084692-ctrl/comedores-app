package com.example.comedores.seguridad;

import java.io.IOException;
import java.util.Objects;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.comedores.dto.EstadoSesion;
import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.repository.UsuarioRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Revoca de inmediato las sesiones de usuarios que el administrador desactivo o a quienes les
 * cambio el rol o el comedor (sin esperar a que venza la sesion).
 */
public class ValidarUsuarioFilter extends OncePerRequestFilter {

    private final UsuarioRepository usuarioRepository;

    public ValidarUsuarioFilter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioActual actual) {
            EstadoSesion bd = usuarioRepository.estadoSesion(actual.getId()).orElse(null);
            if (!sigueVigente(actual, bd)) {
                SecurityContextHolder.clearContext();
                HttpSession sesion = request.getSession(false);
                if (sesion != null) {
                    sesion.invalidate();
                }
            }
        }
        chain.doFilter(request, response);
    }

    private boolean sigueVigente(UsuarioActual actual, EstadoSesion bd) {
        return bd != null
                && bd.estado() == EstadoUsuario.ACTIVO
                && bd.rol() == actual.getRol()
                && Objects.equals(bd.comedorId(), actual.getComedorId());
    }
}
