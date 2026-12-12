package com.example.comedores.seguridad;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador de peticiones por ventana fija de 1 minuto (DISPONIBILIDAD: frena la fuerza bruta
 * y el abuso del registro). Es en memoria: sirve para una sola instancia de la aplicacion.
 */
public class LimitadorVentana {

    private static final long VENTANA_MS = 60_000L;
    private static final int MAX_CLAVES = 10_000;

    private record Ventana(long inicio, int conteo) {
    }

    private final ConcurrentHashMap<String, Ventana> ventanas = new ConcurrentHashMap<>();
    private final int limite;

    public LimitadorVentana(int limitePorMinuto) {
        this.limite = limitePorMinuto;
    }

    /** true si la peticion se permite; false si ya se paso del limite en este minuto. */
    public boolean permitir(String clave, long ahoraMs) {
        if (ventanas.size() > MAX_CLAVES) {
            ventanas.entrySet().removeIf(e -> ahoraMs - e.getValue().inicio() >= VENTANA_MS);
        }
        Ventana nueva = ventanas.compute(clave, (k, actual) -> {
            if (actual == null || ahoraMs - actual.inicio() >= VENTANA_MS) {
                return new Ventana(ahoraMs, 1);
            }
            return new Ventana(actual.inicio(), actual.conteo() + 1);
        });
        return nueva.conteo() <= limite;
    }
}
