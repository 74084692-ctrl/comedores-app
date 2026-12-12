package com.example.comedores.seguridad;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.HeaderWriterFilter;

import com.example.comedores.repository.UsuarioRepository;
import com.example.comedores.service.AuditoriaService;

/**
 * Configuracion central de seguridad. Principios aplicados:
 *  - Denegar por defecto: lo que no esta permitido de forma explicita, se rechaza.
 *  - Autenticacion con sesion (cookie HttpOnly + SameSite=Strict) y proteccion CSRF.
 *  - Autorizacion por rol en la URL (aqui) y por metodo (@PreAuthorize) y por objeto (ContextoSeguridad).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** BCrypt con costo 12; el prefijo {bcrypt} permite cambiar de algoritmo en el futuro. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new DelegatingPasswordEncoder("bcrypt", Map.of("bcrypt", new BCryptPasswordEncoder(12)));
    }

    @Bean
    SecurityFilterChain cadenaDeSeguridad(HttpSecurity http, ManejadorAutenticacion manejador,
                                          UsuarioRepository usuarioRepository, AuditoriaService auditoria,
                                          @Value("${app.seguridad.limite-auth-por-minuto}") int limiteAuth) throws Exception {

        CookieCsrfTokenRepository csrfRepo = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepo.setCookieCustomizer(c -> c.sameSite("Strict"));

        http
            .csrf(c -> c.csrfTokenRepository(csrfRepo).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .authorizeHttpRequests(a -> a
                // Paginas y recursos estaticos (no contienen datos: los datos solo salen de /api)
                .requestMatchers("/", "/index.html", "/login.html", "/registro.html", "/panel.html",
                        "/estilos.css", "/assets/**", "/images/**", "/favicon.ico", "/error").permitAll()
                // Endpoints publicos de autenticacion
                .requestMatchers("/api/auth/csrf", "/api/auth/login", "/api/auth/registro").permitAll()
                // Estado del servicio para el monitoreo (sin detalles)
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                // Solo administradores
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // Todo lo demas de la API exige sesion iniciada (el detalle por rol va en @PreAuthorize)
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll())
            .formLogin(f -> f
                .loginPage("/login.html")
                .loginProcessingUrl("/api/auth/login")
                .successHandler(manejador)
                .failureHandler(manejador))
            .logout(l -> l
                .logoutUrl("/api/auth/logout")
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, auth) -> {
                    if (auth != null) {
                        auditoria.registrarComo(auth.getName(), "LOGOUT", "Usuario", null, null);
                    }
                    response.setStatus(204);
                }))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((request, response, ex) ->
                        JsonUtil.escribir(response, 401, Map.of("estado", 401, "mensaje", "Debes iniciar sesion")))
                .accessDeniedHandler((request, response, ex) -> {
                    auditoria.registrar("ACCESO_DENEGADO", "URL", null, request.getMethod() + " " + request.getRequestURI());
                    JsonUtil.escribir(response, 403, Map.of("estado", 403, "mensaje", "No tienes permiso para esta accion"));
                }))
            // Filtros propios (se crean aqui con new y NO son beans, para que Spring no los registre dos veces)
            .addFilterBefore(new CabecerasSeguridadFilter(), HeaderWriterFilter.class)
            .addFilterBefore(new LimitadorPeticionesFilter(limiteAuth), CsrfFilter.class)
            .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
            .addFilterBefore(new ValidarUsuarioFilter(usuarioRepository), AnonymousAuthenticationFilter.class);

        return http.build();
    }
}
