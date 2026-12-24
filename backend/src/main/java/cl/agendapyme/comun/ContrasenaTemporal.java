package cl.agendapyme.comun;

import java.security.SecureRandom;

/** Contraseñas al azar para entregar a un ADMIN, que debe cambiarlas al entrar. */
public final class ContrasenaTemporal {

    // Sin caracteres que se confunden al dictarlos: 0 O o 1 l I i.
    private static final String MAYUSCULAS = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String MINUSCULAS = "abcdefghjkmnpqrstuvwxyz";
    private static final String TODOS = MAYUSCULAS + MINUSCULAS + "23456789";
    private static final SecureRandom AZAR = new SecureRandom();

    private ContrasenaTemporal() {
    }

    /** 16 caracteres en grupos de 4. Mayúscula, minúscula y guion cumplen ContrasenaSegura. */
    public static String generar() {
        StringBuilder clave = new StringBuilder();
        clave.append(elegir(MAYUSCULAS)).append(elegir(MINUSCULAS));
        for (int i = 2; i < 16; i++) {
            if (i % 4 == 0) {
                clave.append('-');
            }
            clave.append(elegir(TODOS));
        }
        return clave.toString();
    }

    private static char elegir(String caracteres) {
        return caracteres.charAt(AZAR.nextInt(caracteres.length()));
    }
}
