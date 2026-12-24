package cl.agendapyme.horario;

import cl.agendapyme.seguridad.UsuarioActual;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API del horario de atención semanal del negocio. Cada día puede tener varios tramos,
 * por ejemplo de 09:00 a 13:00 y de 15:00 a 19:00.
 *
 * <p>No hay un id en las rutas porque cada negocio tiene un solo horario, y el negocio sale siempre de la sesión.
 * Las reglas y la validación de los datos están en {@link HorarioService}.
 */
@RestController
@RequestMapping("/api/horario")
public class HorarioController {

    private final HorarioService horarios;

    public HorarioController(HorarioService horarios) {
        this.horarios = horarios;
    }

    /** GET /api/horario: tramos de toda la semana, ordenados por día y hora. La lista vacía significa que no hay límite. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public Horario obtener(@AuthenticationPrincipal UsuarioActual usuario) {
        return Horario.desde(horarios.obtener(usuario.negocioId()));
    }

    /**
     * PUT /api/horario: reemplaza la semana completa por los tramos recibidos. Solo ADMIN.
     * Un día sin tramos queda cerrado, pero una lista vacía quita el límite toda la semana.
     * Responde 400 si hay tramos inválidos o que se cruzan.
     */
    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Horario reemplazar(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody HorarioDatos datos) {
        return Horario.desde(horarios.reemplazar(usuario.negocioId(), datos));
    }

    /** Respuesta de la API: los tramos sin sus datos internos. */
    public record Horario(List<TramoDatos> tramos) {

        /** Convierte las entidades de la base en la respuesta. */
        static Horario desde(List<HorarioAtencion> tramos) {
            return new Horario(tramos.stream().map(TramoDatos::desde).toList());
        }
    }
}
