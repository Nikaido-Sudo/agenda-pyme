package cl.agendapyme.seguridad;

import cl.agendapyme.comun.ContrasenaTemporal;
import cl.agendapyme.comun.RecursoNoEncontradoException;
import cl.agendapyme.negocio.Negocio;
import cl.agendapyme.negocio.NegocioRepository;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Restablece la contraseña de un ADMIN. Lo usa solo el comando del servidor:
 * nunca debe llamarse desde un controlador, porque alcanza a cualquier negocio.
 */
@Service
public class RestablecerAdminService {

    private static final Logger log = LoggerFactory.getLogger(RestablecerAdminService.class);

    private final UsuarioRepository usuarios;
    private final NegocioRepository negocios;
    private final PasswordEncoder passwordEncoder;

    public RestablecerAdminService(UsuarioRepository usuarios, NegocioRepository negocios, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.negocios = negocios;
        this.passwordEncoder = passwordEncoder;
    }

    /** Los empleados quedan fuera: a ellos los atiende su ADMIN. */
    @Transactional(readOnly = true)
    public Optional<Admin> buscar(String codigoEmpresa) {
        return negocios.findByCodigo(Negocio.normalizarCodigo(codigoEmpresa))
                .flatMap(n -> usuarios.findByNegocioIdAndRol(n.getId(), Rol.ADMIN)
                        .map(u -> new Admin(u.getId(), n.getId(), u.getNombre(), u.getNombreUsuario(), n.getNombre())));
    }

    /** Devuelve la contraseña temporal, que no se guarda en ninguna otra parte. */
    @Transactional
    public String restablecer(Admin admin) {
        Usuario usuario = usuarios.findByIdAndNegocioIdAndRol(admin.id(), admin.negocioId(), Rol.ADMIN)
                .orElseThrow(() -> new RecursoNoEncontradoException("Administrador"));
        String temporal = ContrasenaTemporal.generar();
        usuario.restablecerContrasena(passwordEncoder.encode(temporal));
        log.warn("Contraseña de ADMIN restablecida desde el servidor: usuario={}, negocio={}",
                usuario.getId(), usuario.getNegocioId());
        return temporal;
    }

    public record Admin(UUID id, UUID negocioId, String nombre, String usuario, String negocio) {
    }
}
