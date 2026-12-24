package cl.agendapyme.reserva;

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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** El negocio y el responsable salen siempre de la sesión. La validación de los datos la hace el servicio. */
@RestController
@RequestMapping("/api/reservas")
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
public class ReservaController {

    private final ReservaService reservas;

    public ReservaController(ReservaService reservas) {
        this.reservas = reservas;
    }

    @GetMapping
    public List<ReservaRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario,
                                         @RequestParam LocalDate desde, @RequestParam LocalDate hasta,
                                         @RequestParam(required = false) UUID profesionalId) {
        return reservas.listar(usuario.negocioId(), desde, hasta, profesionalId);
    }

    @GetMapping("/{id}")
    public ReservaRespuesta obtener(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.obtener(usuario.negocioId(), id);
    }

    @GetMapping("/{id}/bitacora")
    @PreAuthorize("hasRole('ADMIN')")
    public List<BitacoraRespuesta> bitacora(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.bitacora(usuario.negocioId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaRespuesta crear(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody ReservaDatos datos) {
        return reservas.crear(usuario, datos);
    }

    @PutMapping("/{id}")
    public ReservaRespuesta modificar(@AuthenticationPrincipal UsuarioActual usuario,
                                      @PathVariable UUID id, @RequestBody ReservaDatos datos) {
        return reservas.modificar(usuario, id, datos);
    }

    @PostMapping("/{id}/cancelar")
    public ReservaRespuesta cancelar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.cancelar(usuario, id);
    }

    @PostMapping("/{id}/completar")
    public ReservaRespuesta completar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.completar(usuario, id);
    }

    @PostMapping("/{id}/no-asistio")
    public ReservaRespuesta marcarInasistencia(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.marcarInasistencia(usuario, id);
    }
}
