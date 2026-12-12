package com.example.comedores.seguridad;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.example.comedores.exception.ReglaNegocioException;
import com.example.comedores.model.Rol;

/**
 * CONTROL DE ACCESO A NIVEL DE OBJETO (OWASP A01). Aqui se decide a que comedor puede acceder
 * cada rol:
 *  - ADMIN: todos los comedores (lectura y escritura).
 *  - CONSULTA: todos los comedores, solo lectura.
 *  - RESPONSABLE: unicamente su comedor asignado, aunque el cliente envie otro identificador.
 */
@Component
public class ContextoSeguridad {

    public UsuarioActual actual() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof UsuarioActual u)) {
            throw new AccessDeniedException("No autenticado");
        }
        return u;
    }

    public String nombreUsuario() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof UsuarioActual u) {
            return u.getUsername();
        }
        return "anonimo";
    }

    public boolean esAdmin() {
        return actual().getRol() == Rol.ADMIN;
    }

    /** Comedor a usar al LEER. null significa "todos" (solo ADMIN y CONSULTA). */
    public Long comedorParaLeer(Long solicitado) {
        UsuarioActual u = actual();
        if (u.getRol() == Rol.RESPONSABLE) {
            Long propio = comedorPropio(u);
            if (solicitado != null && !solicitado.equals(propio)) {
                throw new AccessDeniedException("No puedes ver datos de otro comedor");
            }
            return propio;
        }
        return solicitado;
    }

    /** Comedor a usar al ESCRIBIR. Nunca devuelve null. CONSULTA no puede escribir. */
    public Long comedorParaEscribir(Long solicitado) {
        UsuarioActual u = actual();
        switch (u.getRol()) {
            case ADMIN:
                if (solicitado == null) {
                    throw new ReglaNegocioException("Indica el comedor");
                }
                return solicitado;
            case RESPONSABLE:
                Long propio = comedorPropio(u);
                if (solicitado != null && !solicitado.equals(propio)) {
                    throw new AccessDeniedException("No puedes modificar datos de otro comedor");
                }
                return propio;
            default:
                throw new AccessDeniedException("Tu rol es de solo lectura");
        }
    }

    /** Verifica que el usuario actual pueda tocar un recurso que pertenece a ese comedor. */
    public void verificarAcceso(Long comedorIdDelRecurso) {
        UsuarioActual u = actual();
        if (u.getRol() == Rol.RESPONSABLE && !comedorIdDelRecurso.equals(u.getComedorId())) {
            throw new AccessDeniedException("El recurso pertenece a otro comedor");
        }
    }

    private Long comedorPropio(UsuarioActual u) {
        if (u.getComedorId() == null) {
            throw new ReglaNegocioException(
                    "Tu cuenta aun no tiene un comedor asignado. Pide al administrador que te lo asigne");
        }
        return u.getComedorId();
    }
}
