package com.example.comedores.seguridad;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Pruebas de DISPONIBILIDAD: el limitador frena el abuso y se recupera solo. */
class LimitadorVentanaTest {

    @Test
    void permiteHastaElLimiteYBloqueaElExceso() {
        LimitadorVentana l = new LimitadorVentana(3);
        assertTrue(l.permitir("1.1.1.1", 0));
        assertTrue(l.permitir("1.1.1.1", 10));
        assertTrue(l.permitir("1.1.1.1", 20));
        assertFalse(l.permitir("1.1.1.1", 30));
    }

    @Test
    void cadaIpTieneSuPropioContador() {
        LimitadorVentana l = new LimitadorVentana(1);
        assertTrue(l.permitir("1.1.1.1", 0));
        assertFalse(l.permitir("1.1.1.1", 1));
        assertTrue(l.permitir("2.2.2.2", 1));
    }

    @Test
    void sePermiteDeNuevoAlPasarElMinuto() {
        LimitadorVentana l = new LimitadorVentana(1);
        assertTrue(l.permitir("1.1.1.1", 0));
        assertFalse(l.permitir("1.1.1.1", 59_999));
        assertTrue(l.permitir("1.1.1.1", 60_000));
    }
}
