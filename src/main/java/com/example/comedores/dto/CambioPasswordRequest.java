package com.example.comedores.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CambioPasswordRequest(
        @NotBlank(message = "La contrasena actual es obligatoria") String actual,
        @NotBlank(message = "La contrasena nueva es obligatoria")
        @Pattern(regexp = PoliticaPassword.REGEX, message = PoliticaPassword.MENSAJE) String nueva) {
}
