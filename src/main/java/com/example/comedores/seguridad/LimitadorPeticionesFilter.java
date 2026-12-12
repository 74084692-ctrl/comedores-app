package com.example.comedores.seguridad;

import java.io.IOException;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Limita los POST de login y registro por direccion IP (DISPONIBILIDAD y fuerza bruta). */
public class LimitadorPeticionesFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(LimitadorPeticionesFilter.class);

    private final LimitadorVentana limitador;

    public LimitadorPeticionesFilter(int limitePorMinuto) {
        this.limitador = new LimitadorVentana(limitePorMinuto);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getRequestURI();
        boolean sensible = "/api/auth/login".equals(ruta) || "/api/auth/registro".equals(ruta);
        return !(sensible && "POST".equalsIgnoreCase(request.getMethod()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!limitador.permitir(request.getRemoteAddr(), System.currentTimeMillis())) {
            log.warn("Limite de peticiones excedido desde {}", request.getRemoteAddr());
            response.setHeader("Retry-After", "60");
            JsonUtil.escribir(response, 429, Map.of("estado", 429,
                    "mensaje", "Demasiados intentos. Espera un minuto e intenta de nuevo"));
            return;
        }
        chain.doFilter(request, response);
    }
}
