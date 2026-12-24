package cl.agendapyme;

import cl.agendapyme.negocio.AdministracionNegocios;
import cl.agendapyme.negocio.NegocioDatos;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Crea empresas cuyo ADMIN, de usuario "admin", ya cambió su contraseña temporal. */
@Component
class NegociosDePrueba {

    static final String CONTRASENA = "Clave-de-prueba";

    private final AdministracionNegocios administracion;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    NegociosDePrueba(AdministracionNegocios administracion, UsuarioRepository usuarios,
                     PasswordEncoder passwordEncoder, JdbcTemplate jdbc) {
        this.administracion = administracion;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
    }

    Usuario crear(String nombre) {
        Usuario admin = administracion.crear(new NegocioDatos(nombre, codigoNuevo(), "Admin", "admin", null)).admin();
        admin.cambiarContrasena(passwordEncoder.encode(CONTRASENA));
        return usuarios.save(admin);
    }

    /** Código con el que ingresa la empresa de este usuario. */
    String codigo(Usuario usuario) {
        return jdbc.queryForObject("SELECT codigo FROM negocio WHERE id = ?", String.class, usuario.getNegocioId());
    }

    static String codigoNuevo() {
        return "n-" + UUID.randomUUID();
    }
}
