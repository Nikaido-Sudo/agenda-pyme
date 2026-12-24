package cl.agendapyme.seguridad;

import cl.agendapyme.negocio.NegocioRepository;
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

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Comprueba las credenciales y bloquea la cuenta 30 minutos tras 3 intentos fallidos.
 * Todo rechazo lanza la misma excepción; el motivo real queda solo en el registro del servidor.
 */
@Service
@Validated
public class AutenticacionService {

    static final int MAXIMO_INTENTOS = 3;
    static final Duration DURACION_BLOQUEO = Duration.ofMinutes(30);

    private static final Logger log = LoggerFactory.getLogger(AutenticacionService.class);

    private final UsuarioRepository usuarios;
    private final NegocioRepository negocios;
    private final PasswordEncoder passwordEncoder;
    private final String hashFalso;

    public AutenticacionService(UsuarioRepository usuarios, NegocioRepository negocios, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.negocios = negocios;
        this.passwordEncoder = passwordEncoder;
        this.hashFalso = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /** Inicio de sesión con empresa, usuario y contraseña. noRollbackFor: el intento fallido debe quedar guardado aunque se lance la excepción. */
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public Usuario autenticar(@NotNull @Valid LoginDatos datos) {
        return verificar(negocios.findByCodigo(datos.empresa())
                .flatMap(n -> usuarios.findByNegocioIdAndNombreUsuario(n.getId(), datos.usuario()))
                .orElse(null), datos.contrasena());
    }

    /** Recibe la fila bloqueada, o null si la empresa o el usuario no existen. */
    private Usuario verificar(Usuario usuario, String contrasena) {
        // Siempre se calcula un hash, para que el tiempo no delate si la cuenta existe.
        boolean coincide = passwordEncoder.matches(
                contrasena, usuario == null ? hashFalso : usuario.getPasswordHash());
        Instant ahora = Instant.now();

        if (usuario == null) {
            log.warn("Inicio de sesión fallido: empresa o usuario no registrado");
            throw new CredencialesInvalidasException();
        }
        if (usuario.estaBloqueado(ahora)) {
            log.warn("Inicio de sesión rechazado: cuenta bloqueada, usuario={}", usuario.getId());
            throw new CredencialesInvalidasException();
        }
        if (!coincide) {
            usuario.registrarIntentoFallido(ahora, MAXIMO_INTENTOS, DURACION_BLOQUEO);
            log.warn("Inicio de sesión fallido: contraseña incorrecta, usuario={}, bloqueado={}",
                    usuario.getId(), usuario.estaBloqueado(ahora));
            throw new CredencialesInvalidasException();
        }
        if (!usuario.isActivo() || !negocios.existsByIdAndActivoTrue(usuario.getNegocioId())) {
            log.warn("Inicio de sesión rechazado: usuario o negocio inactivo, usuario={}", usuario.getId());
            throw new CredencialesInvalidasException();
        }
        usuario.registrarInicioExitoso();
        log.info("Inicio de sesión exitoso: usuario={}, negocio={}", usuario.getId(), usuario.getNegocioId());
        return usuario;
    }

    /** Exige la contraseña actual: un token robado no basta para cambiarla, y los fallos cuentan para el bloqueo. */
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public Usuario cambiarContrasena(@NotNull UsuarioActual actual, @NotNull @Valid CambioContrasenaDatos datos) {
        Usuario usuario = verificar(
                usuarios.findByIdAndNegocioIdAndRol(actual.id(), actual.negocioId(), actual.rol()).orElse(null),
                datos.actual());
        usuario.cambiarContrasena(passwordEncoder.encode(datos.nueva()));
        log.info("Contraseña cambiada: usuario={}, negocio={}", usuario.getId(), usuario.getNegocioId());
        return usuario;
    }
}
