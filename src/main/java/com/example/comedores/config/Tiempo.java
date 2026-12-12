package com.example.comedores.config;

import java.time.LocalDate;
import java.time.ZoneId;

/** La fecha "de hoy" siempre se toma en la hora de Peru, sin importar la zona del servidor. */
public final class Tiempo {

    public static final ZoneId PERU = ZoneId.of("America/Lima");

    private Tiempo() {
    }

    public static LocalDate hoy() {
        return LocalDate.now(PERU);
    }
}
