package com.example.comedores.dto;

import com.example.comedores.model.CategoriaBeneficiario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** El DNI no se edita: si estuvo mal, se desactiva el registro y se crea uno nuevo. */
public record BeneficiarioActualizarRequest(
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre no puede pasar de 120 caracteres") String nombreCompleto,
        @NotNull(message = "La categoria es obligatoria") CategoriaBeneficiario categoria,
        boolean activo) {
}
