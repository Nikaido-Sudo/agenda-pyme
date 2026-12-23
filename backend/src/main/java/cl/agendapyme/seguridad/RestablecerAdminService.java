package cl.agendapyme.seguridad;

import cl.agendapyme.comun.RecursoNoEncontradoException;
import cl.agendapyme.negocio.NegocioRepository;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Optional;
import java.util.UUID;

/**
 * Restablece la contraseña de un ADMIN. Lo usa solo el comando del servidor:
 * nunca debe llamarse desde un controlador, porque alcanza a cualquier negocio.
 */
@Service
public class RestablecerAdminService {

    private static final Logger log = LoggerFactory.getLogger(RestablecerAdminService.class);

    // Sin caracteres que se confunden al dictarlos: 0 O o 1 l I i.
    private static final String MAYUSCULAS = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String MINUSCULAS = "abcdefghjkmnpqrstuvwxyz";
    private static final String TODOS = MAYUSCULAS + MINUSCULAS + "23456789";

    private final UsuarioRepository usuarios;
    private final NegocioRepository negocios;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom azar = new SecureRandom();

    public RestablecerAdminService(UsuarioRepository usuarios, NegocioRepository negocios, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.negocios = negocios;
        this.passwordEncoder = passwordEncoder;
    }

    /** Los empleados quedan fuera: a ellos los atiende su ADMIN. */
    @Transactional(readOnly = true)
    public Optional<Admin> buscar(String email) {
        return usuarios.buscarPorEmail(Usuario.normalizarEmail(email))
                .filter(u -> u.getRol() == Rol.ADMIN)
                .map(u -> new Admin(u.getId(), u.getNegocioId(), u.getNombre(),
                        negocios.buscarNombre(u.getNegocioId()).orElseThrow()));
    }

    /** Devuelve la contraseña temporal, que no se guarda en ninguna otra parte. */
    @Transactional
    public String restablecer(Admin admin) {
        Usuario usuario = usuarios.findByIdAndNegocioIdAndRol(admin.id(), admin.negocioId(), Rol.ADMIN)
                .orElseThrow(() -> new RecursoNoEncontradoException("Administrador"));
        String temporal = generar();
        usuario.restablecerContrasena(passwordEncoder.encode(temporal));
        log.warn("Contraseña de ADMIN restablecida desde el servidor: usuario={}, negocio={}",
                usuario.getId(), usuario.getNegocioId());
        return temporal;
    }

    /** 16 caracteres al azar en grupos de 4. Mayúscula, minúscula y guion cumplen ContrasenaSegura. */
    private String generar() {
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

    private char elegir(String caracteres) {
        return caracteres.charAt(azar.nextInt(caracteres.length()));
    }

    public record Admin(UUID id, UUID negocioId, String nombre, String negocio) {
    }
}
