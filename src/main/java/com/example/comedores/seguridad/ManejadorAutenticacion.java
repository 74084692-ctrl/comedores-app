package com.example.comedores.seguridad;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Component;

import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.service.AuditoriaService;
import com.example.comedores.service.UsuarioService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Decide que responde el sistema ante un login correcto o fallido.
 * Los mensajes de error son genericos para no ayudar a un atacante a adivinar usuarios.
 */
@Component
public class ManejadorAutenticacion implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

    private final UsuarioService usuarioService;
    private final AuditoriaService auditoria;

    public ManejadorAutenticacion(UsuarioService usuarioService, AuditoriaService auditoria) {
        this.usuarioService = usuarioService;
        this.auditoria = auditoria;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        UsuarioActual u = (UsuarioActual) authentication.getPrincipal();

        // La contrasena es correcta, pero la cuenta puede no estar habilitada todavia
        if (u.getEstado() != EstadoUsuario.ACTIVO) {
            new SecurityContextLogoutHandler().logout(request, response, authentication);
            auditoria.registrarComo(u.getUsername(), "LOGIN_RECHAZADO", "Usuario", u.getId(), "Estado " + u.getEstado());
            String mensaje = u.getEstado() == EstadoUsuario.PENDIENTE
                    ? "Tu cuenta esta pendiente de aprobacion por el administrador"
                    : "Tu cuenta esta desactivada. Comunicate con el administrador";
            JsonUtil.escribir(response, 403, Map.of("estado", 403, "mensaje", mensaje));
            return;
        }

        usuarioService.registrarLoginExitoso(u.getId());
        auditoria.registrarComo(u.getUsername(), "LOGIN_OK", "Usuario", u.getId(), null);

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("estado", 200);
        cuerpo.put("usuario", u.getUsername());
        cuerpo.put("rol", u.getRol().name());
        JsonUtil.escribir(response, 200, cuerpo);
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String usuario = request.getParameter("username");

        if (exception instanceof LockedException) {
            JsonUtil.escribir(response, 423, Map.of("estado", 423,
                    "mensaje", "Cuenta bloqueada temporalmente por intentos fallidos. Intenta mas tarde o pide al administrador que la desbloquee"));
            return;
        }
        if (exception instanceof BadCredentialsException && usuario != null && !usuario.isBlank()) {
            usuarioService.registrarFalloLogin(usuario);
        }
        JsonUtil.escribir(response, 401, Map.of("estado", 401, "mensaje", "Usuario o contrasena incorrectos"));
    }
}
