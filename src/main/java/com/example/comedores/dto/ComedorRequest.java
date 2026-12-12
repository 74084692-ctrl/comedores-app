package com.example.comedores.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ComedorRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede pasar de 120 caracteres") String nombre,
        @NotBlank(message = "La direccion es obligatoria")
        @Size(max = 200, message = "La direccion no puede pasar de 200 caracteres") String direccion,
        @NotBlank(message = "El distrito es obligatorio")
        @Size(max = 60, message = "El distrito no puede pasar de 60 caracteres") String distrito,
        @Min(value = 1, message = "La capacidad debe ser al menos 1")
        @Max(value = 2000, message = "La capacidad maxima es 2000") int capacidad,
        boolean activo) {
}
