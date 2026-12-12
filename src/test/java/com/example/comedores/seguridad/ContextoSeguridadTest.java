package com.example.comedores.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.example.comedores.exception.ReglaNegocioException;
import com.example.comedores.model.Comedor;
import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.model.Rol;
import com.example.comedores.model.Usuario;

/** Pruebas del control de acceso por objeto (OWASP A01): que puede ver y tocar cada rol. */
class ContextoSeguridadTest {

    private final ContextoSeguridad contexto = new ContextoSeguridad();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private void iniciarSesion(Rol rol, Long comedorId) {
        Usuario u = new Usuario();
        u.setId(7L);
        u.setUsuario("prueba");
        u.setPasswordHash("x");
        u.setRol(rol);
        u.setEstado(EstadoUsuario.ACTIVO);
        if (comedorId != null) {
            Comedor c = new Comedor();
            c.setId(comedorId);
            u.setComedor(c);
        }
        UsuarioActual actual = new UsuarioActual(u);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(actual, null, actual.getAuthorities()));
    }

    @Test
    void responsableSoloVeSuComedor() {
        iniciarSesion(Rol.RESPONSABLE, 1L);
        assertEquals(1L, contexto.comedorParaLeer(null));
        assertEquals(1L, contexto.comedorParaLeer(1L));
        assertThrows(AccessDeniedException.class, () -> contexto.comedorParaLeer(2L));
    }

    @Test
    void responsableNoPuedeEscribirEnOtroComedor() {
        iniciarSesion(Rol.RESPONSABLE, 1L);
        assertEquals(1L, contexto.comedorParaEscribir(null));
        assertThrows(AccessDeniedException.class, () -> contexto.comedorParaEscribir(2L));
        assertThrows(AccessDeniedException.class, () -> contexto.verificarAcceso(2L));
    }

    @Test
    void responsableSinComedorAsignadoRecibeUnMensajeClaro() {
        iniciarSesion(Rol.RESPONSABLE, null);
        assertThrows(ReglaNegocioException.class, () -> contexto.comedorParaLeer(null));
    }

    @Test
    void adminVeTodoYDebeIndicarComedorAlEscribir() {
        iniciarSesion(Rol.ADMIN, null);
        assertNull(contexto.comedorParaLeer(null));
        assertEquals(5L, contexto.comedorParaLeer(5L));
        assertEquals(5L, contexto.comedorParaEscribir(5L));
        assertThrows(ReglaNegocioException.class, () -> contexto.comedorParaEscribir(null));
        contexto.verificarAcceso(99L);
    }

    @Test
    void consultaPuedeLeerPeroNoEscribir() {
        iniciarSesion(Rol.CONSULTA, null);
        assertNull(contexto.comedorParaLeer(null));
        assertThrows(AccessDeniedException.class, () -> contexto.comedorParaEscribir(1L));
    }

    @Test
    void sinSesionSeDeniegaElAcceso() {
        assertThrows(AccessDeniedException.class, () -> contexto.actual());
    }
}
