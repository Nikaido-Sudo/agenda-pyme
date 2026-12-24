package cl.agendapyme.negocio;

import cl.agendapyme.comun.ContrasenaTemporal;
import cl.agendapyme.comun.RecursoDuplicadoException;
import cl.agendapyme.comun.RecursoNoEncontradoException;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Optional;

/**
 * Alta y suspensión de empresas. La usan solo los comandos del servidor:
 * nunca debe llamarse desde un controlador, porque alcanza a cualquier negocio.
 */
@Service
@Validated
@Transactional(readOnly = true)
public class AdministracionNegocios {

    private static final Logger log = LoggerFactory.getLogger(AdministracionNegocios.class);

    private final NegocioRepository negocios;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    public AdministracionNegocios(NegocioRepository negocios, UsuarioRepository usuarios, PasswordEncoder passwordEncoder) {
        this.negocios = negocios;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
    }

    /** Crea la empresa y su ADMIN en una sola transacción. La contraseña temporal no se guarda en ninguna otra parte. */
    @Transactional
    public Alta crear(@NotNull @Valid NegocioDatos datos) {
        if (existe(datos.codigo())) {
            throw new RecursoDuplicadoException("Ya existe una empresa con ese código");
        }
        Negocio negocio = negocios.save(new Negocio(datos.nombre(), datos.codigo()));
        String temporal = ContrasenaTemporal.generar();
        Usuario admin = new Usuario(negocio.getId(), datos.nombreAdmin(), datos.usuarioAdmin(), datos.emailAdmin(),
                passwordEncoder.encode(temporal), Rol.ADMIN);
        admin.exigirCambioContrasena();
        usuarios.save(admin);
        log.warn("Empresa creada desde el servidor: negocio={}, usuario={}", negocio.getId(), admin.getId());
        return new Alta(admin, temporal);
    }

    public boolean existe(String codigo) {
        return buscar(codigo).isPresent();
    }

    public Optional<Negocio> buscar(String codigo) {
        return negocios.findByCodigo(Negocio.normalizarCodigo(codigo));
    }

    public List<Resumen> listar() {
        return negocios.findAllByOrderByNombreAsc().stream()
                .map(n -> new Resumen(n.getCodigo(), n.getNombre(), n.isActivo(),
                        usuarios.findByNegocioIdAndRol(n.getId(), Rol.ADMIN).map(Usuario::getNombreUsuario).orElse("-")))
                .toList();
    }

    /** Nadie de la empresa puede entrar y las sesiones abiertas dejan de servir. Sus datos se conservan. */
    @Transactional
    public void suspender(String codigo) {
        Negocio negocio = obtener(codigo);
        negocio.suspender();
        log.warn("Empresa suspendida desde el servidor: negocio={}", negocio.getId());
    }

    @Transactional
    public void reactivar(String codigo) {
        Negocio negocio = obtener(codigo);
        negocio.reactivar();
        log.warn("Empresa reactivada desde el servidor: negocio={}", negocio.getId());
    }

    private Negocio obtener(String codigo) {
        return buscar(codigo).orElseThrow(() -> new RecursoNoEncontradoException("Empresa"));
    }

    public record Resumen(String codigo, String nombre, boolean activo, String usuarioAdmin) {
    }

    public record Alta(Usuario admin, String contrasenaTemporal) {

        /** Sin la contraseña, para que nunca llegue a un log. */
        @Override
        public String toString() {
            return "Alta[oculto]";
        }
    }
}
