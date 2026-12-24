package cl.agendapyme.seguridad;

import cl.agendapyme.comun.Consola;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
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
        ejecutar(Consola.delSistema());
    }

    /** La contraseña se escribe solo en la salida, nunca en el log. */
    public void ejecutar(Consola consola) throws IOException {
        consola.escribir("Restablecer la contraseña de un ADMIN. Antes, confirma su identidad (docs/OPERACION.md).");
        String codigo = consola.preguntar("Código de la empresa: ");
        Optional<RestablecerAdminService.Admin> admin = codigo == null ? Optional.empty() : servicio.buscar(codigo);
        if (admin.isEmpty()) {
            consola.escribir("No hay una empresa con ese código. No se cambió nada.");
            return;
        }
        consola.escribir("Empresa: " + admin.get().negocio());
        consola.escribir("ADMIN:   " + admin.get().nombre() + " (usuario: " + admin.get().usuario() + ")");
        if (!consola.confirmar("restablecer su contraseña")) {
            consola.escribir("Cancelado. No se cambió nada.");
            return;
        }
        String temporal = servicio.restablecer(admin.get());
        consola.escribir("Contraseña temporal: " + temporal);
        consola.escribir("No se volverá a mostrar. El ADMIN deberá cambiarla al entrar.");
    }
}
