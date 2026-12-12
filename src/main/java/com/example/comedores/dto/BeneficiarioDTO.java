package com.example.comedores.dto;

public record BeneficiarioDTO(Long id, Long comedorId, String comedorNombre, String nombreCompleto,
        String dniEnmascarado, String categoria, boolean consentimiento, boolean activo) {
}
