package com.example.comedores.dto;

import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.model.Rol;

/** Datos minimos para saber si una sesion abierta sigue siendo valida. */
public record EstadoSesion(EstadoUsuario estado, Rol rol, Long comedorId) {
}
