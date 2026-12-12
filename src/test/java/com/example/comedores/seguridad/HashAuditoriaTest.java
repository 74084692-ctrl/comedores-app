package com.example.comedores.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/** Pruebas de INTEGRIDAD de la bitacora: cualquier cambio en un registro cambia su hash. */
class HashAuditoriaTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 10, 8, 30, 0);

    @Test
    void esDeterminista() {
        String a = HashAuditoria.calcular(HashAuditoria.GENESIS, FECHA, "admin", "LOGIN_OK", "Usuario", "1", null, "127.0.0.1");
        String b = HashAuditoria.calcular(HashAuditoria.GENESIS, FECHA, "admin", "LOGIN_OK", "Usuario", "1", null, "127.0.0.1");
        assertEquals(a, b);
        assertEquals(64, a.length());
    }

    @Test
    void cualquierCambioAlteraElHash() {
        String base = HashAuditoria.calcular(HashAuditoria.GENESIS, FECHA, "admin", "LOGIN_OK", "Usuario", "1", "x", "1.1.1.1");
        assertNotEquals(base, HashAuditoria.calcular(HashAuditoria.GENESIS, FECHA, "otro", "LOGIN_OK", "Usuario", "1", "x", "1.1.1.1"));
        assertNotEquals(base, HashAuditoria.calcular(HashAuditoria.GENESIS, FECHA, "admin", "LOGIN_OK", "Usuario", "2", "x", "1.1.1.1"));
        assertNotEquals(base, HashAuditoria.calcular(HashAuditoria.GENESIS, FECHA.plusSeconds(1), "admin", "LOGIN_OK", "Usuario", "1", "x", "1.1.1.1"));
        assertNotEquals(base, HashAuditoria.calcular("1".repeat(64), FECHA, "admin", "LOGIN_OK", "Usuario", "1", "x", "1.1.1.1"));
    }

    @Test
    void laCadenaDependeDelRegistroAnterior() {
        String h1 = HashAuditoria.calcular(HashAuditoria.GENESIS, FECHA, "admin", "A", null, null, null, null);
        String h2 = HashAuditoria.calcular(h1, FECHA, "admin", "B", null, null, null, null);
        String h2Alterado = HashAuditoria.calcular("0".repeat(63) + "1", FECHA, "admin", "B", null, null, null, null);
        assertNotEquals(h2, h2Alterado);
    }
}
