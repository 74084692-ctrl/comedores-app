package com.example.comedores.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * CONFIDENCIALIDAD de datos personales en reposo.
 * - AES-256-GCM: cifra el DNI (cifrado autenticado: si alguien lo altera, al descifrar falla).
 * - HMAC-SHA-256: huella del DNI para buscar y evitar duplicados sin guardar el DNI en claro.
 * A partir de la clave maestra se derivan dos claves distintas (una para cada uso).
 */
@Service
public class ServicioCifrado {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec claveAes;
    private final SecretKeySpec claveHmac;
    private final SecureRandom azar = new SecureRandom();

    public ServicioCifrado(@Value("${app.seguridad.clave-cifrado}") String claveBase64) {
        byte[] maestra;
        try {
            maestra = Base64.getDecoder().decode(claveBase64.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("app.seguridad.clave-cifrado no es Base64 valido");
        }
        if (maestra.length != 32) {
            throw new IllegalStateException("app.seguridad.clave-cifrado debe ser de 32 bytes (256 bits) en Base64");
        }
        this.claveAes = new SecretKeySpec(derivar(maestra, "cifrado-aes"), "AES");
        this.claveHmac = new SecretKeySpec(derivar(maestra, "huella-hmac"), "HmacSHA256");
    }

    /** Devuelve Base64(iv + texto cifrado). Cada llamada usa un IV distinto. */
    public String cifrar(String textoPlano) {
        try {
            byte[] iv = new byte[IV_BYTES];
            azar.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, claveAes, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = cipher.doFinal(textoPlano.getBytes(StandardCharsets.UTF_8));

            byte[] salida = new byte[iv.length + cifrado.length];
            System.arraycopy(iv, 0, salida, 0, iv.length);
            System.arraycopy(cifrado, 0, salida, iv.length, cifrado.length);
            return Base64.getEncoder().encodeToString(salida);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo cifrar el dato", e);
        }
    }

    public String descifrar(String base64) {
        try {
            byte[] datos = Base64.getDecoder().decode(base64);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, claveAes, new GCMParameterSpec(TAG_BITS, datos, 0, IV_BYTES));
            byte[] plano = cipher.doFinal(datos, IV_BYTES, datos.length - IV_BYTES);
            return new String(plano, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("No se pudo descifrar el dato (clave incorrecta o dato alterado)", e);
        }
    }

    /** Huella determinista (hex) para comparar DNI sin descifrar. */
    public String huella(String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(claveHmac);
            return HexFormat.of().formatHex(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo calcular la huella", e);
        }
    }

    /** 12345678 -> *****678 (minimiza la exposicion del dato en pantalla). */
    public static String enmascararDni(String dni) {
        if (dni == null || dni.length() < 4) {
            return "****";
        }
        return "*****" + dni.substring(dni.length() - 3);
    }

    private static byte[] derivar(byte[] maestra, String etiqueta) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(maestra, "HmacSHA256"));
            return mac.doFinal(etiqueta.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
