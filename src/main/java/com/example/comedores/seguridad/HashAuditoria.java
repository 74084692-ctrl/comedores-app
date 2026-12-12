package com.example.comedores.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

/** Calcula el hash SHA-256 que encadena cada registro de auditoria con el anterior. */
public final class HashAuditoria {

    public static final String GENESIS = "0".repeat(64);

    private HashAuditoria() {
    }

    public static String calcular(String hashPrevio, LocalDateTime fecha, String usuario, String accion,
                                  String entidad, String entidadId, String detalle, String ip) {
        String texto = String.join("|",
                hashPrevio,
                fecha.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                nvl(usuario), nvl(accion), nvl(entidad), nvl(entidadId), nvl(detalle), nvl(ip));
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}
