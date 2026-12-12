package com.example.comedores.seguridad;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.model.Rol;
import com.example.comedores.model.Usuario;

/** Representa al usuario autenticado dentro de Spring Security (se guarda en la sesion). */
public class UsuarioActual implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String usuario;
    private final String passwordHash;
    private final Rol rol;
    private final EstadoUsuario estado;
    private final Long comedorId;
    private final LocalDateTime bloqueadoHasta;

    public UsuarioActual(Usuario u) {
        this.id = u.getId();
        this.usuario = u.getUsuario();
        this.passwordHash = u.getPasswordHash();
        this.rol = u.getRol();
        this.estado = u.getEstado();
        this.comedorId = u.getComedor() == null ? null : u.getComedor().getId();
        this.bloqueadoHasta = u.getBloqueadoHasta();
    }

    public Long getId() { return id; }
    public Rol getRol() { return rol; }
    public EstadoUsuario getEstado() { return estado; }
    public Long getComedorId() { return comedorId; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return usuario; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    /** Bloqueo temporal por intentos fallidos: se levanta solo al pasar la hora de bloqueadoHasta. */
    @Override
    public boolean isAccountNonLocked() {
        return bloqueadoHasta == null || !bloqueadoHasta.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    /**
     * Siempre true a proposito: el estado (PENDIENTE/INACTIVO) se revisa DESPUES de validar la
     * contrasena, para no revelar a un atacante que una cuenta existe y en que estado esta.
     */
    @Override
    public boolean isEnabled() { return true; }
}
