package com.example.comedores.dto;

import java.time.LocalDateTime;

public record AuditoriaDTO(Long id, LocalDateTime fecha, String usuario, String accion, String entidad,
        String entidadId, String detalle, String ip) {
}
