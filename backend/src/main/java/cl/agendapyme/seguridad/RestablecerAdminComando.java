package cl.agendapyme.seguridad;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.util.Optional;

/** Comando interactivo del servidor. Ver docs/OPERACION.md. */
@Component
@Profile(RestablecerAdminComando.NOMBRE)
public class RestablecerAdminComando implements ApplicationRunner {

    public static final String NOMBRE = "restablecer-admin";

    private final RestablecerAdminService servicio;

    public RestablecerAdminComando(RestablecerAdminService servicio) {
        this.servicio = servicio;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        ejecutar(new BufferedReader(new InputStreamReader(System.in)), System.out);
    }

    /** La contraseña se escribe solo en la salida, nunca en el log. */
    public void ejecutar(BufferedReader entrada, PrintStream salida) throws IOException {
        salida.println("Restablecer la contraseña de un ADMIN. Antes, confirma su identidad (docs/OPERACION.md).");
        Optional<RestablecerAdminService.Admin> admin = servicio.buscar(preguntar(entrada, salida, "Correo del ADMIN: "));
        if (admin.isEmpty()) {
            salida.println("No hay un ADMIN con ese correo. No se cambió nada.");
            return;
        }
        salida.println("Negocio: " + admin.get().negocio());
        salida.println("ADMIN:   " + admin.get().nombre());
        if (!"SI".equals(preguntar(entrada, salida, "Escribe SI para restablecer su contraseña: "))) {
            salida.println("Cancelado. No se cambió nada.");
            return;
        }
        String temporal = servicio.restablecer(admin.get());
        salida.println("Contraseña temporal: " + temporal);
        salida.println("No se volverá a mostrar. El ADMIN deberá cambiarla al entrar.");
    }

    private static String preguntar(BufferedReader entrada, PrintStream salida, String pregunta) throws IOException {
        salida.print(pregunta);
        salida.flush();
        String respuesta = entrada.readLine();
        return respuesta == null ? "" : respuesta.strip();
    }
}
