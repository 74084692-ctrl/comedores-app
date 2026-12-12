package com.example.comedores.dto;

import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.model.Rol;

import jakarta.validation.constraints.NotNull;

/** Cambios que un administrador puede hacer: rol, estado (aprobar/desactivar) y comedor asignado. */
public record UsuarioActualizarRequest(
        @NotNull(message = "El rol es obligatorio") Rol rol,
        @NotNull(message = "El estado es obligatorio") EstadoUsuario estado,
        Long comedorId) {
}
