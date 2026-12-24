package cl.agendapyme.usuario;

import cl.agendapyme.comun.RecursoDuplicadoException;
import cl.agendapyme.comun.RecursoNoEncontradoException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

/** Cuentas de los empleados. Solo alcanza a los usuarios EMPLEADO del negocio: el ADMIN queda fuera de estas operaciones. */
@Service
@Validated
@Transactional(readOnly = true)
public class EmpleadoService {

    private static final Logger log = LoggerFactory.getLogger(EmpleadoService.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    public EmpleadoService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
    }

    /** Crea la cuenta con una contraseña inicial de cambio obligatorio. Se guarda solo su hash, nunca la contraseña. */
    @Transactional
    public Usuario crear(UUID negocioId, @NotNull @Valid EmpleadoDatos datos) {
        if (usuarios.existsByNegocioIdAndNombreUsuario(negocioId, datos.usuario())) {
            throw new RecursoDuplicadoException("Ya existe una cuenta con ese nombre de usuario");
        }
        Usuario empleado = new Usuario(negocioId, datos.nombre(), datos.usuario(), datos.email(),
                passwordEncoder.encode(datos.contrasenaInicial()), Rol.EMPLEADO);
        empleado.exigirCambioContrasena();
        usuarios.save(empleado);
        log.info("Empleado creado: usuario={}, negocio={}", empleado.getId(), negocioId);
        return empleado;
    }

    /** Todos los empleados, activos e inactivos, por orden alfabético. */
    public List<Usuario> listar(UUID negocioId) {
        return usuarios.findByNegocioIdAndRolOrderByNombreAsc(negocioId, Rol.EMPLEADO);
    }

    /** Permite que el empleado vuelva a ingresar. Debe iniciar sesión de nuevo. */
    @Transactional
    public void activar(UUID negocioId, UUID empleadoId) {
        obtener(negocioId, empleadoId).activar();
        log.info("Empleado activado: usuario={}, negocio={}", empleadoId, negocioId);
    }

    /** También invalida sus sesiones abiertas. */
    @Transactional
    public void desactivar(UUID negocioId, UUID empleadoId) {
        obtener(negocioId, empleadoId).desactivar();
        log.info("Empleado desactivado: usuario={}, negocio={}", empleadoId, negocioId);
    }

    /** También cierra sus sesiones abiertas y levanta el bloqueo por intentos fallidos. */
    @Transactional
    public void restablecerContrasena(UUID negocioId, UUID empleadoId, @NotNull @Valid ContrasenaInicialDatos datos) {
        obtener(negocioId, empleadoId).restablecerContrasena(passwordEncoder.encode(datos.contrasenaInicial()));
        log.info("Contraseña de empleado restablecida: usuario={}, negocio={}", empleadoId, negocioId);
    }

    /** Busca al empleado en el negocio y bloquea su fila. Con el id del ADMIN no encuentra nada, porque filtra por rol. */
    private Usuario obtener(UUID negocioId, UUID empleadoId) {
        return usuarios.findByIdAndNegocioIdAndRol(empleadoId, negocioId, Rol.EMPLEADO)
                .orElseThrow(() -> new RecursoNoEncontradoException("Empleado"));
    }
}
