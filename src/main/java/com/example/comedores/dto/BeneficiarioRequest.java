package com.example.comedores.dto;

import com.example.comedores.model.CategoriaBeneficiario;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Alta de beneficiario. El consentimiento es obligatorio (Ley 29733). */
public record BeneficiarioRequest(
        Long comedorId,
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre no puede pasar de 120 caracteres") String nombreCompleto,
        @NotBlank(message = "El DNI es obligatorio")
        @Pattern(regexp = "^\\d{8}$", message = "El DNI debe tener exactamente 8 digitos") String dni,
        @NotNull(message = "La categoria es obligatoria") CategoriaBeneficiario categoria,
        @AssertTrue(message = "Se necesita el consentimiento de la persona para registrar sus datos") boolean consentimiento) {
}
