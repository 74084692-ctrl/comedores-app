package com.example.comedores.dto;

import java.math.BigDecimal;

public record InsumoDTO(Long id, Long comedorId, String comedorNombre, String nombre, String unidad,
        BigDecimal stock, BigDecimal stockMinimo, boolean bajoStock) {
}
