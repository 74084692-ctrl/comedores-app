package com.example.comedores.dto;

/** Indicadores de impacto social y de operacion mostrados en el panel. */
public record ResumenDTO(long comedoresActivos, long beneficiariosActivos, long racionesHoy,
        long racionesUltimos7Dias, long personasAtendidas7Dias, long insumosBajoStock) {
}
