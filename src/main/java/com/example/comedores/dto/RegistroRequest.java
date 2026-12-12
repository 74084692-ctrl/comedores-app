package com.example.comedores.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Autoregistro publico. El rol y el estado NO vienen del cliente: los fija el servidor. */
public record RegistroRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{4,30}$", message = "El usuario debe tener de 4 a 30 caracteres (letras, numeros, punto, guion)") String usuario,
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es valido")
        @Size(max = 120, message = "El correo es demasiado largo") String correo,
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre es demasiado largo") String nombreCompleto,
        @NotBlank(message = "La contrasena es obligatoria")
        @Pattern(regexp = PoliticaPassword.REGEX, message = PoliticaPassword.MENSAJE) String password) {
}
