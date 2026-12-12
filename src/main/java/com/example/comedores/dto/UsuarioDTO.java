package com.example.comedores.dto;

import java.time.LocalDateTime;

public record UsuarioDTO(Long id, String usuario, String correo, String nombreCompleto, String rol, String estado,
        Long comedorId, String comedorNombre, boolean bloqueado, LocalDateTime ultimoAcceso, LocalDateTime creadoEn) {
}
