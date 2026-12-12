package com.example.comedores.dto;

import java.time.LocalDate;

public record RacionDTO(Long id, Long comedorId, String comedorNombre, Long beneficiarioId,
        String beneficiarioNombre, LocalDate fecha, String tipo, String registradoPor) {
}
