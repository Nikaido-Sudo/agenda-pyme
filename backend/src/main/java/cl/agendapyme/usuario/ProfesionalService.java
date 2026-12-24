package cl.agendapyme.usuario;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Quiénes pueden atender una reserva: todos los usuarios activos del negocio, incluido el ADMIN. */
@Service
@Transactional(readOnly = true)
public class ProfesionalService {

    private final UsuarioRepository usuarios;

    public ProfesionalService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public List<Usuario> listar(UUID negocioId) {
        return usuarios.findByNegocioIdAndActivoTrueOrderByNombreAsc(negocioId);
    }
}
