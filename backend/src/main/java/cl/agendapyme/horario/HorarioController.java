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

/** El negocio sale siempre de la sesión. La validación de los datos la hace el servicio. */
@RestController
@RequestMapping("/api/horario")
public class HorarioController {

    private final HorarioService horarios;

    public HorarioController(HorarioService horarios) {
        this.horarios = horarios;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
    public Horario obtener(@AuthenticationPrincipal UsuarioActual usuario) {
        return Horario.desde(horarios.obtener(usuario.negocioId()));
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Horario reemplazar(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody HorarioDatos datos) {
        return Horario.desde(horarios.reemplazar(usuario.negocioId(), datos));
    }

    public record Horario(List<TramoDatos> tramos) {

        static Horario desde(List<HorarioAtencion> tramos) {
            return new Horario(tramos.stream().map(TramoDatos::desde).toList());
        }
    }
}
