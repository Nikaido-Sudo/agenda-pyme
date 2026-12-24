package cl.agendapyme.usuario;

import cl.agendapyme.seguridad.UsuarioActual;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API con las personas que pueden atender una reserva, para elegirlas al agendar o filtrar la agenda.
 *
 * <p>Está separada de {@link EmpleadoController}, que gestiona las cuentas y es solo para el ADMIN:
 * aquí puede consultar también un EMPLEADO, así que solo entrega el id y el nombre, sin usuario ni correo.
 */
@RestController
@RequestMapping("/api/profesionales")
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
public class ProfesionalController {

    private final ProfesionalService profesionales;

    public ProfesionalController(ProfesionalService profesionales) {
        this.profesionales = profesionales;
    }

    /** GET /api/profesionales: usuarios activos del negocio, incluido el ADMIN, por orden alfabético. */
    @GetMapping
    public List<ProfesionalRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario) {
        return profesionales.listar(usuario.negocioId()).stream()
                // El último dato indica si es la misma persona que consulta.
                .map(u -> new ProfesionalRespuesta(u.getId(), u.getNombre(), u.getId().equals(usuario.id())))
                .toList();
    }
}
