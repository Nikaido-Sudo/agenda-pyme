package cl.agendapyme.comun;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;

/** Preguntas y respuestas de los comandos del servidor. */
public record Consola(BufferedReader entrada, PrintStream salida) {

    public static Consola delSistema() {
        return new Consola(new BufferedReader(new InputStreamReader(System.in)), System.out);
    }

    public void escribir(String texto) {
        salida.println(texto);
    }

    /** Sin espacios alrededor. Devuelve null si se cerró la entrada. */
    public String preguntar(String pregunta) throws IOException {
        salida.print(pregunta);
        salida.flush();
        String respuesta = entrada.readLine();
        return respuesta == null ? null : respuesta.strip();
    }

    /** Solo un "SI" exacto confirma. */
    public boolean confirmar(String accion) throws IOException {
        return "SI".equals(preguntar("Escribe SI para " + accion + ": "));
    }
}
