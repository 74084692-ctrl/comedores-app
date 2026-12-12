package com.example.comedores.dto;

import java.time.LocalDate;

import com.example.comedores.model.TipoRacion;

import jakarta.validation.constraints.NotNull;

/** Si no se envia fecha, se usa la de hoy. */
public record RacionRequest(
        @NotNull(message = "El beneficiario es obligatorio") Long beneficiarioId,
        @NotNull(message = "El tipo de racion es obligatorio") TipoRacion tipo,
        LocalDate fecha) {
}
