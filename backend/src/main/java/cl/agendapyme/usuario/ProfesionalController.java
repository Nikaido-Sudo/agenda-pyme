package cl.agendapyme.usuario;

import cl.agendapyme.seguridad.UsuarioActual;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Para agendar. La gestión de las cuentas está en {@link EmpleadoController}, solo para el ADMIN. */
@RestController
@RequestMapping("/api/profesionales")
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
public class ProfesionalController {

    private final ProfesionalService profesionales;

    public ProfesionalController(ProfesionalService profesionales) {
        this.profesionales = profesionales;
    }

    @GetMapping
    public List<ProfesionalRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario) {
        return profesionales.listar(usuario.negocioId()).stream()
                .map(u -> new ProfesionalRespuesta(u.getId(), u.getNombre(), u.getId().equals(usuario.id())))
                .toList();
    }
}
