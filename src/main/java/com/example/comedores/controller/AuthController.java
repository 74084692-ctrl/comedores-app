package com.example.comedores.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.comedores.dto.CambioPasswordRequest;
import com.example.comedores.dto.PerfilDTO;
import com.example.comedores.dto.RegistroRequest;
import com.example.comedores.service.UsuarioService;

import jakarta.validation.Valid;

/**
 * Autenticacion. El login (POST /api/auth/login) y el cierre de sesion (POST /api/auth/logout)
 * los atiende Spring Security directamente; ver SecurityConfig.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // Sirve para que el navegador reciba la cookie XSRF-TOKEN antes de hacer un POST
    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf() {
        return ResponseEntity.noContent().build();
    }

    // REGISTRO: crea una cuenta pendiente de aprobacion
    @PostMapping("/registro")
    public ResponseEntity<Map<String, Object>> registrar(@Valid @RequestBody RegistroRequest request) {
        usuarioService.registrarPublico(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("estado", 201,
                "mensaje", "Registro recibido. Un administrador debe aprobar tu cuenta antes de que puedas ingresar"));
    }

    // QUIEN SOY: datos de la sesion actual
    @GetMapping("/yo")
    public PerfilDTO yo() {
        return usuarioService.perfil();
    }

    @PostMapping("/cambiar-password")
    public ResponseEntity<Void> cambiarPassword(@Valid @RequestBody CambioPasswordRequest request) {
        usuarioService.cambiarPassword(request);
        return ResponseEntity.noContent().build();
    }
}
