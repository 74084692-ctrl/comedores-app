package com.example.comedores.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.comedores.dto.CambioPasswordRequest;
import com.example.comedores.dto.PerfilDTO;
import com.example.comedores.dto.PoliticaPassword;
import com.example.comedores.dto.RegistroRequest;
import com.example.comedores.dto.ResetPasswordRequest;
import com.example.comedores.dto.UsuarioActualizarRequest;
import com.example.comedores.dto.UsuarioAdminRequest;
import com.example.comedores.dto.UsuarioDTO;
import com.example.comedores.exception.RecursoNoEncontradoException;
import com.example.comedores.exception.ReglaNegocioException;
import com.example.comedores.mapper.Mapeador;
import com.example.comedores.model.Comedor;
import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.model.Rol;
import com.example.comedores.model.Usuario;
import com.example.comedores.repository.ComedorRepository;
import com.example.comedores.repository.UsuarioRepository;
import com.example.comedores.seguridad.ContextoSeguridad;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final ComedorRepository comedorRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoria;
    private final ContextoSeguridad contexto;
    private final int maxIntentos;
    private final int minutosBloqueo;

    public UsuarioService(UsuarioRepository usuarioRepository, ComedorRepository comedorRepository,
                              PasswordEncoder passwordEncoder, AuditoriaService auditoria, ContextoSeguridad contexto,
                              @Value("${app.seguridad.max-intentos}") int maxIntentos,
                              @Value("${app.seguridad.minutos-bloqueo}") int minutosBloqueo) {
        this.usuarioRepository = usuarioRepository;
        this.comedorRepository = comedorRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoria = auditoria;
        this.contexto = contexto;
        this.maxIntentos = maxIntentos;
        this.minutosBloqueo = minutosBloqueo;
    }

    // ------------------------------------------------------------------ registro y perfil
    @Transactional
    public void registrarPublico(RegistroRequest request) {
        String usuario = normalizar(request.usuario());
        String correo = normalizar(request.correo());
        PoliticaPassword.validarExtra(request.password(), usuario);

        // Mensaje unico para no revelar cual de los dos datos ya existe
        if (usuarioRepository.existsByUsuario(usuario) || usuarioRepository.existsByCorreo(correo)) {
            throw new ReglaNegocioException("El usuario o el correo ya estan en uso");
        }

        Usuario u = nuevoUsuario(usuario, correo, request.nombreCompleto(), request.password());
        // El rol y el estado los decide el servidor, nunca el cliente (evita escalada de privilegios)
        u.setRol(Rol.RESPONSABLE);
        u.setEstado(EstadoUsuario.PENDIENTE);
        usuarioRepository.save(u);
        auditoria.registrarComo(usuario, "REGISTRO_USUARIO", "Usuario", u.getId(), "Cuenta pendiente de aprobacion");
    }
    @Transactional(readOnly = true)
    public PerfilDTO perfil() {
        Usuario u = usuarioRepository.findById(contexto.actual().getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        Comedor c = u.getComedor();
        return new PerfilDTO(u.getUsuario(), u.getNombreCompleto(), u.getRol().name(),
                c == null ? null : c.getId(), c == null ? null : c.getNombre());
    }
    @Transactional
    public void cambiarPassword(CambioPasswordRequest request) {
        Usuario u = usuarioRepository.findById(contexto.actual().getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        if (!passwordEncoder.matches(request.actual(), u.getPasswordHash())) {
            auditoria.registrar("CAMBIO_PASSWORD_FALLIDO", "Usuario", u.getId(), "Contrasena actual incorrecta");
            throw new ReglaNegocioException("La contrasena actual no es correcta");
        }
        if (request.actual().equals(request.nueva())) {
            throw new ReglaNegocioException("La contrasena nueva debe ser distinta de la actual");
        }
        PoliticaPassword.validarExtra(request.nueva(), u.getUsuario());

        u.setPasswordHash(passwordEncoder.encode(request.nueva()));
        usuarioRepository.save(u);
        auditoria.registrar("CAMBIO_PASSWORD", "Usuario", u.getId(), null);
    }

    // ------------------------------------------------------------------ administracion
    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar() {
        return usuarioRepository.listarTodos().stream().map(Mapeador::aDTO).toList();
    }
    @Transactional
    public UsuarioDTO crear(UsuarioAdminRequest request) {
        String usuario = normalizar(request.usuario());
        String correo = normalizar(request.correo());
        PoliticaPassword.validarExtra(request.password(), usuario);

        if (usuarioRepository.existsByUsuario(usuario) || usuarioRepository.existsByCorreo(correo)) {
            throw new ReglaNegocioException("El usuario o el correo ya estan en uso");
        }

        Usuario u = nuevoUsuario(usuario, correo, request.nombreCompleto(), request.password());
        u.setRol(request.rol());
        u.setEstado(EstadoUsuario.ACTIVO);
        u.setComedor(comedorSegunRol(request.rol(), request.comedorId()));
        usuarioRepository.save(u);
        auditoria.registrar("USUARIO_CREADO", "Usuario", u.getId(), "rol=" + u.getRol());
        return Mapeador.aDTO(u);
    }
    @Transactional
    public UsuarioDTO actualizar(Long id, UsuarioActualizarRequest request) {
        Usuario u = obtener(id);

        // Regla: un administrador no puede quitarse a si mismo el acceso (evita quedarse sin admin)
        if (u.getId().equals(contexto.actual().getId())
                && (request.rol() != Rol.ADMIN || request.estado() != EstadoUsuario.ACTIVO)) {
            throw new ReglaNegocioException("No puedes quitarte tu propio rol de administrador ni desactivarte");
        }

        EstadoUsuario estadoAnterior = u.getEstado();
        Rol rolAnterior = u.getRol();

        u.setRol(request.rol());
        u.setEstado(request.estado());
        u.setComedor(comedorSegunRol(request.rol(), request.comedorId()));
        usuarioRepository.save(u);

        String detalle = "rol " + rolAnterior + "->" + u.getRol() + ", estado " + estadoAnterior + "->" + u.getEstado();
        String accion = (estadoAnterior == EstadoUsuario.PENDIENTE && u.getEstado() == EstadoUsuario.ACTIVO)
                ? "USUARIO_APROBADO" : "USUARIO_MODIFICADO";
        auditoria.registrar(accion, "Usuario", u.getId(), detalle);
        return Mapeador.aDTO(u);
    }
    @Transactional
    public void desbloquear(Long id) {
        Usuario u = obtener(id);
        u.setIntentosFallidos(0);
        u.setBloqueadoHasta(null);
        usuarioRepository.save(u);
        auditoria.registrar("USUARIO_DESBLOQUEADO", "Usuario", u.getId(), null);
    }
    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        Usuario u = obtener(id);
        PoliticaPassword.validarExtra(request.nueva(), u.getUsuario());
        u.setPasswordHash(passwordEncoder.encode(request.nueva()));
        u.setIntentosFallidos(0);
        u.setBloqueadoHasta(null);
        usuarioRepository.save(u);
        auditoria.registrar("PASSWORD_RESTABLECIDA", "Usuario", u.getId(), "Por un administrador");
    }

    // ------------------------------------------------------------------ proceso de login
    @Transactional
    public void registrarFalloLogin(String usuario) {
        String clave = normalizar(usuario);
        usuarioRepository.findByUsuario(clave).ifPresent(u -> {
            int intentos = u.getIntentosFallidos() + 1;
            if (intentos >= maxIntentos) {
                u.setBloqueadoHasta(LocalDateTime.now().plusMinutes(minutosBloqueo));
                u.setIntentosFallidos(0);
                usuarioRepository.save(u);
                auditoria.registrarComo(u.getUsuario(), "LOGIN_BLOQUEO", "Usuario", u.getId(),
                        "Bloqueo por " + maxIntentos + " intentos fallidos");
            } else {
                u.setIntentosFallidos(intentos);
                usuarioRepository.save(u);
                auditoria.registrarComo(u.getUsuario(), "LOGIN_FALLIDO", "Usuario", u.getId(),
                        "Intento " + intentos + " de " + maxIntentos);
            }
        });
    }
    @Transactional
    public void registrarLoginExitoso(Long id) {
        usuarioRepository.findById(id).ifPresent(u -> {
            u.setIntentosFallidos(0);
            u.setBloqueadoHasta(null);
            u.setUltimoAcceso(LocalDateTime.now());
            usuarioRepository.save(u);
        });
    }

    // ------------------------------------------------------------------ auxiliares

    private Usuario nuevoUsuario(String usuario, String correo, String nombre, String password) {
        Usuario u = new Usuario();
        u.setUsuario(usuario);
        u.setCorreo(correo);
        u.setNombreCompleto(nombre.trim());
        u.setPasswordHash(passwordEncoder.encode(password));
        return u;
    }

    // Solo el RESPONSABLE necesita comedor; para los otros roles se deja vacio
    private Comedor comedorSegunRol(Rol rol, Long comedorId) {
        if (rol != Rol.RESPONSABLE) {
            return null;
        }
        if (comedorId == null) {
            throw new ReglaNegocioException("Un responsable debe tener un comedor asignado");
        }
        return comedorRepository.findById(comedorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el comedor con id " + comedorId));
    }

    private Usuario obtener(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id));
    }

    private static String normalizar(String texto) {
        return texto.trim().toLowerCase(Locale.ROOT);
    }
}
