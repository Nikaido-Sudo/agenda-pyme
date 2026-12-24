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
 * API de los servicios que ofrece el negocio (por ejemplo, un corte de pelo), con su duración y precio.
 *
 * <p>El negocio sale siempre de la sesión. Las reglas y la validación de los datos están en {@link ServicioService}.
 *
 * <p>Exige ADMIN salvo en las consultas, que también puede hacer un EMPLEADO porque las necesita para agendar.
 * El permiso de la clase es el más estricto: si a un endpoint nuevo se le olvida el suyo, queda solo para el ADMIN.
 */
@RestController
@RequestMapping("/api/servicios")
@PreAuthorize("hasRole('ADMIN')")
public class ServicioController {

    /** Permiso de las consultas. */
    private static final String CUALQUIER_ROL = "hasAnyRole('ADMIN', 'EMPLEADO')";

    private final ServicioService servicios;

    public ServicioController(ServicioService servicios) {
        this.servicios = servicios;
    }

    /**
     * GET /api/servicios?soloActivos=true: lista los servicios por orden alfabético.
     * Con {@code soloActivos}, solo los que se pueden agendar; sin él, también los desactivados.
     */
    @GetMapping
    @PreAuthorize(CUALQUIER_ROL)
    public List<ServicioRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario,
                                          @RequestParam(defaultValue = "false") boolean soloActivos) {
        List<Servicio> encontrados = soloActivos
                ? servicios.listarActivos(usuario.negocioId())
                : servicios.listar(usuario.negocioId());
        return encontrados.stream().map(ServicioRespuesta::desde).toList();
    }

    /** GET /api/servicios/{id}: datos de un servicio. Responde 404 si no existe o es de otro negocio. */
    @GetMapping("/{id}")
    @PreAuthorize(CUALQUIER_ROL)
    public ServicioRespuesta obtener(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return ServicioRespuesta.desde(servicios.obtener(usuario.negocioId(), id));
    }

    /**
     * POST /api/servicios: crea un servicio y responde 201 con sus datos. Solo ADMIN.
     * Responde 400 si hay datos inválidos y 409 si ya existe uno con ese nombre.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicioRespuesta crear(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody ServicioDatos datos) {
        return ServicioRespuesta.desde(servicios.crear(usuario.negocioId(), datos));
    }

    /**
     * PUT /api/servicios/{id}: reemplaza el nombre, la duración y el precio. Solo ADMIN.
     * No cambia las reservas ya creadas: cada una guarda su propio término y precio.
     */
    @PutMapping("/{id}")
    public ServicioRespuesta actualizar(@AuthenticationPrincipal UsuarioActual usuario,
                                        @PathVariable UUID id, @RequestBody ServicioDatos datos) {
        return ServicioRespuesta.desde(servicios.actualizar(usuario.negocioId(), id, datos));
    }

    /** POST /api/servicios/{id}/activar: permite volver a agendar el servicio. Solo ADMIN. Responde 204, sin contenido. */
    @PostMapping("/{id}/activar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        servicios.activar(usuario.negocioId(), id);
    }

    /**
     * POST /api/servicios/{id}/desactivar: el servicio deja de ofrecerse para reservas nuevas. Solo ADMIN.
     * No se borra, porque las reservas que ya lo usan lo necesitan. Responde 204, sin contenido.
     */
    @PostMapping("/{id}/desactivar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        servicios.desactivar(usuario.negocioId(), id);
    }
}
