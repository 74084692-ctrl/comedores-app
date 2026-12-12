package com.example.comedores.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.comedores.dto.AuditoriaDTO;
import com.example.comedores.dto.Pagina;
import com.example.comedores.dto.ResetPasswordRequest;
import com.example.comedores.dto.UsuarioActualizarRequest;
import com.example.comedores.dto.UsuarioAdminRequest;
import com.example.comedores.dto.UsuarioDTO;
import com.example.comedores.dto.VerificacionAuditoriaDTO;
import com.example.comedores.service.AuditoriaService;
import com.example.comedores.service.UsuarioService;

import jakarta.validation.Valid;

/** Administracion de usuarios y auditoria. Doble proteccion: regla de URL y @PreAuthorize. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UsuarioService usuarioService;
    private final AuditoriaService auditoriaService;

    public AdminController(UsuarioService usuarioService, AuditoriaService auditoriaService) {
        this.usuarioService = usuarioService;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/usuarios")
    public List<UsuarioDTO> listarUsuarios() {
        return usuarioService.listar();
    }

    @PostMapping("/usuarios")
    public ResponseEntity<UsuarioDTO> crearUsuario(@Valid @RequestBody UsuarioAdminRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(request));
    }

    // Aprobar, desactivar, cambiar rol o comedor
    @PutMapping("/usuarios/{id}")
    public UsuarioDTO actualizarUsuario(@PathVariable Long id, @Valid @RequestBody UsuarioActualizarRequest request) {
        return usuarioService.actualizar(id, request);
    }

    @PostMapping("/usuarios/{id}/desbloquear")
    public ResponseEntity<Void> desbloquear(@PathVariable Long id) {
        usuarioService.desbloquear(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/usuarios/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        usuarioService.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/auditoria")
    public Pagina<AuditoriaDTO> auditoria(@RequestParam(required = false) String accion,
                                          @RequestParam(defaultValue = "0") int pagina,
                                          @RequestParam(defaultValue = "20") int tamano) {
        return auditoriaService.listar(accion, pagina, tamano);
    }

    @GetMapping("/auditoria/verificar")
    public VerificacionAuditoriaDTO verificarAuditoria() {
        return auditoriaService.verificarCadena();
    }
}
