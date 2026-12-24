package cl.agendapyme.usuario;

import cl.agendapyme.seguridad.UsuarioActual;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * API para que el ADMIN gestione las cuentas de sus empleados. Todos los endpoints son solo para el ADMIN.
 *
 * <p>Solo alcanza a usuarios con rol EMPLEADO del mismo negocio. Con el id del propio ADMIN o de alguien
 * de otro negocio responde 404, así que el ADMIN no puede desactivarse a sí mismo por error.
 *
 * <p>El negocio sale siempre de la sesión. Las reglas y la validación de los datos están en {@link EmpleadoService}.
 */
@RestController
@RequestMapping("/api/empleados")
@PreAuthorize("hasRole('ADMIN')")
public class EmpleadoController {

    private final EmpleadoService empleados;

    public EmpleadoController(EmpleadoService empleados) {
        this.empleados = empleados;
    }

    /** GET /api/empleados: lista los empleados por orden alfabético, activos e inactivos. */
    @GetMapping
    public List<EmpleadoRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario) {
        return empleados.listar(usuario.negocioId()).stream().map(EmpleadoRespuesta::desde).toList();
    }

    /**
     * POST /api/empleados: crea la cuenta con una contraseña inicial, que el empleado debe cambiar al ingresar.
     * Responde 201 con sus datos, 400 si hay datos inválidos y 409 si el nombre de usuario ya existe en el negocio.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmpleadoRespuesta crear(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody EmpleadoDatos datos) {
        return EmpleadoRespuesta.desde(empleados.crear(usuario.negocioId(), datos));
    }

    /** POST /api/empleados/{id}/activar: el empleado puede volver a ingresar. Responde 204, sin contenido. */
    @PostMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        empleados.activar(usuario.negocioId(), id);
    }

    /**
     * POST /api/empleados/{id}/desactivar: el empleado ya no puede ingresar y sus sesiones abiertas dejan de servir.
     * La cuenta no se borra, porque sus reservas y la bitácora la necesitan. Responde 204, sin contenido.
     */
    @PostMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        empleados.desactivar(usuario.negocioId(), id);
    }

    /**
     * POST /api/empleados/{id}/restablecer-contrasena: para quien olvidó la suya. El ADMIN asigna una inicial,
     * que el empleado debe cambiar al ingresar. También cierra sus sesiones y levanta el bloqueo por intentos fallidos.
     */
    @PostMapping("/{id}/restablecer-contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecerContrasena(@AuthenticationPrincipal UsuarioActual usuario,
                                      @PathVariable UUID id, @RequestBody ContrasenaInicialDatos datos) {
        empleados.restablecerContrasena(usuario.negocioId(), id, datos);
    }
}
