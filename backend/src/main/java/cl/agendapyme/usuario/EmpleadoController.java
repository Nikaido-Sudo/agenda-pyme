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

/** El negocio sale siempre de la sesión. La validación de los datos la hace el servicio. */
@RestController
@RequestMapping("/api/empleados")
@PreAuthorize("hasRole('ADMIN')")
public class EmpleadoController {

    private final EmpleadoService empleados;

    public EmpleadoController(EmpleadoService empleados) {
        this.empleados = empleados;
    }

    @GetMapping
    public List<EmpleadoRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario) {
        return empleados.listar(usuario.negocioId()).stream().map(EmpleadoRespuesta::desde).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmpleadoRespuesta crear(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody EmpleadoDatos datos) {
        return EmpleadoRespuesta.desde(empleados.crear(usuario.negocioId(), datos));
    }

    @PostMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        empleados.activar(usuario.negocioId(), id);
    }

    @PostMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        empleados.desactivar(usuario.negocioId(), id);
    }

    @PostMapping("/{id}/restablecer-contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecerContrasena(@AuthenticationPrincipal UsuarioActual usuario,
                                      @PathVariable UUID id, @RequestBody ContrasenaInicialDatos datos) {
        empleados.restablecerContrasena(usuario.negocioId(), id, datos);
    }
}
