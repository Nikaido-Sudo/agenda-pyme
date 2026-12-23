package cl.agendapyme.servicio;

import cl.agendapyme.seguridad.UsuarioActual;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * El negocio sale siempre de la sesión. Exige ADMIN salvo en las consultas,
 * que también puede hacer un EMPLEADO.
 */
@RestController
@RequestMapping("/api/servicios")
@PreAuthorize("hasRole('ADMIN')")
public class ServicioController {

    private static final String CUALQUIER_ROL = "hasAnyRole('ADMIN', 'EMPLEADO')";

    private final ServicioService servicios;

    public ServicioController(ServicioService servicios) {
        this.servicios = servicios;
    }

    @GetMapping
    @PreAuthorize(CUALQUIER_ROL)
    public List<ServicioRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario,
                                          @RequestParam(defaultValue = "false") boolean soloActivos) {
        List<Servicio> encontrados = soloActivos
                ? servicios.listarActivos(usuario.negocioId())
                : servicios.listar(usuario.negocioId());
        return encontrados.stream().map(ServicioRespuesta::desde).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize(CUALQUIER_ROL)
    public ServicioRespuesta obtener(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return ServicioRespuesta.desde(servicios.obtener(usuario.negocioId(), id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicioRespuesta crear(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody ServicioDatos datos) {
        return ServicioRespuesta.desde(servicios.crear(usuario.negocioId(), datos));
    }

    @PutMapping("/{id}")
    public ServicioRespuesta actualizar(@AuthenticationPrincipal UsuarioActual usuario,
                                        @PathVariable UUID id, @RequestBody ServicioDatos datos) {
        return ServicioRespuesta.desde(servicios.actualizar(usuario.negocioId(), id, datos));
    }

    @PostMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        servicios.activar(usuario.negocioId(), id);
    }

    @PostMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        servicios.desactivar(usuario.negocioId(), id);
    }
}
