package com.example.comedores.dto;

import java.util.Locale;
import java.util.Set;

import com.example.comedores.exception.ReglaNegocioException;

/** Politica de contrasenas: longitud minima, complejidad basica y rechazo de claves comunes. */
public final class PoliticaPassword {

    // De 10 a 72 caracteres (72 es el maximo que procesa BCrypt) con minuscula, mayuscula y numero
    public static final String REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{10,72}$";
    public static final String MENSAJE = "La contrasena debe tener entre 10 y 72 caracteres, con mayuscula, minuscula y numero";

    private static final Set<String> COMUNES = Set.of(
            "password123", "contrasena123", "qwerty12345", "admin12345", "123456789a",
            "comedor1234", "huancayo123", "peru2024", "peru2025", "peru2026");

    private PoliticaPassword() {
    }

    /** Reglas que no se pueden expresar con una expresion regular. */
    public static void validarExtra(String password, String usuario) {
        String minuscula = password.toLowerCase(Locale.ROOT);
        if (usuario != null && !usuario.isBlank() && minuscula.contains(usuario.toLowerCase(Locale.ROOT))) {
            throw new ReglaNegocioException("La contrasena no debe contener el nombre de usuario");
        }
        for (String comun : COMUNES) {
            if (minuscula.contains(comun)) {
                throw new ReglaNegocioException("La contrasena es demasiado comun. Elige otra");
            }
        }
    }
}
