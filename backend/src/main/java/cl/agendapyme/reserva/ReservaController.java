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

/**
 * API de las reservas: ver la agenda, crear, modificar y cerrar reservas, y consultar su bitácora.
 *
 * <p>Una reserva nace AGENDADA y se cierra como CANCELADA, COMPLETADA o NO_ASISTIO.
 * Una vez cerrada ya no se puede modificar ni volver a cerrar: responde 409.
 *
 * <p>El negocio y el responsable salen siempre de la sesión. Por eso las acciones que modifican reciben
 * al {@code usuario} completo: el servicio necesita su rol para las excepciones y su id para la bitácora.
 * Las reglas y la validación de los datos están en {@link ReservaService}.
 *
 * <p>Un EMPLEADO puede actuar sobre todas las reservas del negocio, no solo las suyas.
 */
@RestController
@RequestMapping("/api/reservas")
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
public class ReservaController {

    private final ReservaService reservas;

    public ReservaController(ReservaService reservas) {
        this.reservas = reservas;
    }

    /**
     * GET /api/reservas?desde=2026-12-01&amp;hasta=2026-12-07: reservas entre esos días, ambos incluidos.
     * Con {@code profesionalId}, solo las de ese profesional. Incluye las canceladas.
     * Responde 422 (RANGO_INVALIDO) si el rango está invertido o supera los 31 días.
     */
    @GetMapping
    public List<ReservaRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario,
                                         @RequestParam LocalDate desde, @RequestParam LocalDate hasta,
                                         @RequestParam(required = false) UUID profesionalId) {
        return reservas.listar(usuario.negocioId(), desde, hasta, profesionalId);
    }

    /** GET /api/reservas/{id}: datos de una reserva. Responde 404 si no existe o es de otro negocio. */
    @GetMapping("/{id}")
    public ReservaRespuesta obtener(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.obtener(usuario.negocioId(), id);
    }

    /** GET /api/reservas/{id}/bitacora: quién hizo cada cambio en la reserva y cuándo. Solo ADMIN. */
    @GetMapping("/{id}/bitacora")
    @PreAuthorize("hasRole('ADMIN')")
    public List<BitacoraRespuesta> bitacora(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.bitacora(usuario.negocioId(), id);
    }

    /**
     * POST /api/reservas: agenda una reserva y responde 201 con sus datos.
     * La hora de término y el precio los calcula el sistema según el servicio elegido.
     *
     * <p>Responde 404 si el cliente, el servicio o el profesional no existen en el negocio, 409 si el profesional
     * ya tiene ocupada esa hora, y 422 si el servicio está inactivo o falta permiso o confirmación
     * para agendar fuera del horario o en el pasado.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaRespuesta crear(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody ReservaDatos datos) {
        return reservas.crear(usuario, datos);
    }

    /**
     * PUT /api/reservas/{id}: modifica una reserva que sigue agendada. Tiene los mismos errores que crear.
     * Además, {@code datos.version()} debe ser la que tenía la reserva al abrirla: si otra persona
     * la cambió entretanto responde 409, para no pisar ese cambio.
     */
    @PutMapping("/{id}")
    public ReservaRespuesta modificar(@AuthenticationPrincipal UsuarioActual usuario,
                                      @PathVariable UUID id, @RequestBody ReservaDatos datos) {
        return reservas.modificar(usuario, id, datos);
    }

    /** POST /api/reservas/{id}/cancelar: cancela la reserva y libera la hora del profesional. */
    @PostMapping("/{id}/cancelar")
    public ReservaRespuesta cancelar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.cancelar(usuario, id);
    }

    /** POST /api/reservas/{id}/completar: marca que el cliente fue atendido. Responde 422 si la reserva aún no comienza. */
    @PostMapping("/{id}/completar")
    public ReservaRespuesta completar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.completar(usuario, id);
    }

    /** POST /api/reservas/{id}/no-asistio: marca que el cliente no llegó. Responde 422 si la reserva aún no comienza. */
    @PostMapping("/{id}/no-asistio")
    public ReservaRespuesta marcarInasistencia(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return reservas.marcarInasistencia(usuario, id);
    }
}
