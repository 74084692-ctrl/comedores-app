package com.example.comedores.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;

import org.junit.jupiter.api.Test;

/** Pruebas de CONFIDENCIALIDAD: el DNI se cifra, no se puede alterar y la huella no revela el dato. */
class ServicioCifradoTest {

    private static final String CLAVE = Base64.getEncoder().encodeToString(new byte[32]);
    private final ServicioCifrado cifrado = new ServicioCifrado(CLAVE);

    @Test
    void cifraYDescifraElMismoTexto() {
        String cifrado1 = cifrado.cifrar("12345678");
        assertFalse(cifrado1.contains("12345678"));
        assertEquals("12345678", cifrado.descifrar(cifrado1));
    }

    @Test
    void cadaCifradoUsaUnIvDistinto() {
        assertNotEquals(cifrado.cifrar("12345678"), cifrado.cifrar("12345678"));
    }

    @Test
    void detectaDatosAlterados() {
        byte[] datos = Base64.getDecoder().decode(cifrado.cifrar("12345678"));
        datos[datos.length - 1] ^= 0x01; // se cambia un solo bit
        String alterado = Base64.getEncoder().encodeToString(datos);
        assertThrows(IllegalStateException.class, () -> cifrado.descifrar(alterado));
    }

    @Test
    void otraClaveNoPuedeDescifrar() {
        byte[] otra = new byte[32];
        otra[0] = 1;
        ServicioCifrado distinto = new ServicioCifrado(Base64.getEncoder().encodeToString(otra));
        String texto = cifrado.cifrar("12345678");
        assertThrows(IllegalStateException.class, () -> distinto.descifrar(texto));
    }

    @Test
    void laHuellaEsEstableYDistintaParaOtroDni() {
        assertEquals(cifrado.huella("12345678"), cifrado.huella("12345678"));
        assertNotEquals(cifrado.huella("12345678"), cifrado.huella("12345679"));
        assertEquals(64, cifrado.huella("12345678").length());
    }

    @Test
    void enmascaraElDni() {
        assertEquals("*****678", ServicioCifrado.enmascararDni("12345678"));
        assertEquals("****", ServicioCifrado.enmascararDni(null));
    }

    @Test
    void rechazaClavesInvalidas() {
        assertThrows(IllegalStateException.class, () -> new ServicioCifrado("no-es-base64!!"));
        assertThrows(IllegalStateException.class,
                () -> new ServicioCifrado(Base64.getEncoder().encodeToString(new byte[16])));
    }
}
