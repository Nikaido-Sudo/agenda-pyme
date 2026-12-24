package cl.agendapyme.negocio;

import cl.agendapyme.comun.Consola;
import cl.agendapyme.usuario.Usuario;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

/** Comandos interactivos del servidor para administrar empresas. Ver docs/OPERACION.md. */
@Component
@Profile({NegociosComando.CREAR, NegociosComando.LISTAR, NegociosComando.SUSPENDER, NegociosComando.REACTIVAR})
public class NegociosComando implements ApplicationRunner {

    public static final String CREAR = "crear-negocio";
    public static final String LISTAR = "listar-negocios";
    public static final String SUSPENDER = "suspender-negocio";
    public static final String REACTIVAR = "reactivar-negocio";
    public static final List<String> NOMBRES = List.of(CREAR, LISTAR, SUSPENDER, REACTIVAR);

    private final AdministracionNegocios negocios;
    private final Validator validador;
    private final Environment entorno;

    public NegociosComando(AdministracionNegocios negocios, Validator validador, Environment entorno) {
        this.negocios = negocios;
        this.validador = validador;
        this.entorno = entorno;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        for (String nombre : NOMBRES) {
            if (entorno.matchesProfiles(nombre)) {
                ejecutar(nombre, Consola.delSistema());
            }
        }
    }

    public void ejecutar(String nombre, Consola consola) throws IOException {
        switch (nombre) {
            case CREAR -> crear(consola);
            case LISTAR -> listar(consola);
            case SUSPENDER -> cambiarEstado(consola, false);
            case REACTIVAR -> cambiarEstado(consola, true);
            default -> throw new IllegalArgumentException(nombre);
        }
    }

    /** La contraseña se escribe solo en la salida, nunca en el log. */
    private void crear(Consola consola) throws IOException {
        String nombre = pedir(consola, "Nombre de la empresa: ", "nombre", String::strip);
        String codigo = nombre == null ? null : pedirCodigo(consola);
        String admin = codigo == null ? null : pedir(consola, "Nombre del administrador: ", "nombreAdmin", String::strip);
        String usuario = admin == null ? null : pedir(consola, "Usuario del administrador (ej: ana): ", "usuarioAdmin",
                Usuario::normalizarNombreUsuario);
        String correo = usuario == null ? null : pedir(consola, "Correo del administrador (opcional, Enter para omitir): ",
                "emailAdmin", valor -> valor);
        if (correo == null || !consola.confirmar("crear la empresa " + codigo)) {
            consola.escribir("Cancelado. No se creó nada.");
            return;
        }
        var alta = negocios.crear(new NegocioDatos(nombre, codigo, admin, usuario, correo));
        consola.escribir("");
        consola.escribir("Empresa creada. Entrega estos datos a su administrador:");
        consola.escribir("  Enlace:              /ingresar/" + codigo + "  (después de la dirección de tu sitio)");
        consola.escribir("  Empresa:             " + codigo);
        consola.escribir("  Usuario:             " + usuario);
        consola.escribir("  Contraseña temporal: " + alta.contrasenaTemporal());
        consola.escribir("La contraseña no se volverá a mostrar. Deberá cambiarla al entrar.");
    }

    private String pedirCodigo(Consola consola) throws IOException {
        while (true) {
            String codigo = pedir(consola, "Código de la empresa (ej: estudio-ana, no se puede cambiar): ", "codigo",
                    Negocio::normalizarCodigo);
            if (codigo == null || !negocios.existe(codigo)) {
                return codigo;
            }
            consola.escribir("  Ya existe una empresa con ese código.");
        }
    }

    /** Repite la pregunta hasta recibir un valor válido. Devuelve null si se cerró la entrada. */
    private String pedir(Consola consola, String pregunta, String campo, UnaryOperator<String> normalizar) throws IOException {
        while (true) {
            String respuesta = consola.preguntar(pregunta);
            if (respuesta == null) {
                return null;
            }
            String valor = normalizar.apply(respuesta);
            Set<ConstraintViolation<NegocioDatos>> errores = validador.validateValue(NegocioDatos.class, campo, valor);
            if (errores.isEmpty()) {
                return valor;
            }
            errores.forEach(e -> consola.escribir("  " + e.getMessage()));
        }
    }

    private void listar(Consola consola) {
        var lista = negocios.listar();
        if (lista.isEmpty()) {
            consola.escribir("Aún no hay empresas.");
        }
        for (var n : lista) {
            consola.escribir("%-40s %-10s admin: %-20s %s"
                    .formatted(n.codigo(), n.activo() ? "activa" : "suspendida", n.usuarioAdmin(), n.nombre()));
        }
    }

    private void cambiarEstado(Consola consola, boolean activar) throws IOException {
        String codigo = consola.preguntar("Código de la empresa: ");
        Optional<Negocio> negocio = codigo == null ? Optional.empty() : negocios.buscar(codigo);
        if (negocio.isEmpty()) {
            consola.escribir("No hay una empresa con ese código. No se cambió nada.");
            return;
        }
        consola.escribir("Empresa: " + negocio.get().getNombre());
        if (!consola.confirmar(activar ? "reactivarla" : "suspenderla")) {
            consola.escribir("Cancelado. No se cambió nada.");
            return;
        }
        if (activar) {
            negocios.reactivar(codigo);
            consola.escribir("Empresa reactivada. Su equipo puede volver a entrar.");
        } else {
            negocios.suspender(codigo);
            consola.escribir("Empresa suspendida. Nadie de su equipo puede entrar y sus datos se conservan.");
        }
    }
}
