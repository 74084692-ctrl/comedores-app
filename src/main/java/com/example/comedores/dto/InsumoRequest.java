package com.example.comedores.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InsumoRequest(
        Long comedorId,
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres") String nombre,
        @NotBlank(message = "La unidad es obligatoria")
        @Size(max = 20, message = "La unidad no puede pasar de 20 caracteres") String unidad,
        @NotNull(message = "El stock es obligatorio")
        @DecimalMin(value = "0", message = "El stock no puede ser negativo") BigDecimal stock,
        @NotNull(message = "El stock minimo es obligatorio")
        @DecimalMin(value = "0", message = "El stock minimo no puede ser negativo") BigDecimal stockMinimo) {
}
