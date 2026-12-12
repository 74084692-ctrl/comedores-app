package com.example.comedores.dto;

import com.example.comedores.model.Rol;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Alta de usuario hecha por un administrador (puede elegir rol y comedor). */
public record UsuarioAdminRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{4,30}$", message = "El usuario debe tener de 4 a 30 caracteres (letras, numeros, punto, guion)") String usuario,
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es valido")
        @Size(max = 120, message = "El correo es demasiado largo") String correo,
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre es demasiado largo") String nombreCompleto,
        @NotBlank(message = "La contrasena es obligatoria")
        @Pattern(regexp = PoliticaPassword.REGEX, message = PoliticaPassword.MENSAJE) String password,
        @NotNull(message = "El rol es obligatorio") Rol rol,
        Long comedorId) {
}
