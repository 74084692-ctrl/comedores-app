package com.example.comedores.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.comedores.exception.ReglaNegocioException;

class PoliticaPasswordTest {

    private static boolean cumple(String clave) {
        return clave.matches(PoliticaPassword.REGEX);
    }

    @Test
    void aceptaUnaClaveFuerte() {
        assertTrue(cumple("Comedor2026Seguro"));
    }

    @Test
    void rechazaClavesCortasOSinComplejidad() {
        assertFalse(cumple("Corta1A"));
        assertFalse(cumple("todominusculas123"));
        assertFalse(cumple("TODOMAYUSCULAS123"));
        assertFalse(cumple("SinNumerosAquiDentro"));
    }

    @Test
    void rechazaMasDe72Caracteres() {
        assertFalse(cumple("Aa1" + "x".repeat(70)));
    }

    @Test
    void rechazaClaveQueContieneElUsuario() {
        assertThrows(ReglaNegocioException.class, () -> PoliticaPassword.validarExtra("Maria.Perez2026X", "maria.perez"));
    }

    @Test
    void rechazaClavesComunes() {
        assertThrows(ReglaNegocioException.class, () -> PoliticaPassword.validarExtra("Password123Xx", "juan"));
    }

    @Test
    void aceptaUnaClaveNoComun() {
        PoliticaPassword.validarExtra("Quinua&Papa2026", "juan");
    }
}
