package com.example.comedores.dto;

import java.util.List;

/** Respuesta paginada: el listado de la pagina y los totales. */
public record Pagina<T>(List<T> contenido, int pagina, int tamano, long total) {
}
