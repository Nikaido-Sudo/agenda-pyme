package cl.agendapyme.comun;

import java.util.Locale;

/** Formato único y dígito verificador del RUT chileno. */
public final class Rut {

    private Rut() {
    }

    /** Quita puntos, espacios y guion, y devuelve el formato 12345678-5. Un texto vacío pasa a null. */
    public static String normalizar(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpio = texto.replaceAll("[.\\s-]", "").toUpperCase(Locale.ROOT);
        if (limpio.length() < 2) {
            return limpio;
        }
        int corte = limpio.length() - 1;
        return limpio.substring(0, corte) + "-" + limpio.substring(corte);
    }

    /** Revisa el formato y el dígito verificador (módulo 11). */
    public static boolean esValido(String texto) {
        String rut = normalizar(texto);
        if (rut == null || !rut.matches("[1-9][0-9]{0,7}-[0-9K]")) {
            return false;
        }
        int suma = 0;
        int factor = 2;
        for (int i = rut.length() - 3; i >= 0; i--) {
            suma += (rut.charAt(i) - '0') * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - suma % 11;
        char esperado = resto == 11 ? '0' : resto == 10 ? 'K' : (char) ('0' + resto);
        return rut.charAt(rut.length() - 1) == esperado;
    }
}
