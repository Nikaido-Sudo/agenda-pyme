package cl.agendapyme.horario;

import cl.agendapyme.comun.RecursoNoEncontradoException;
import cl.agendapyme.negocio.NegocioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Service
@Validated
@Transactional(readOnly = true)
public class HorarioService {

    private final HorarioRepository horarios;
    private final NegocioRepository negocios;

    public HorarioService(HorarioRepository horarios, NegocioRepository negocios) {
        this.horarios = horarios;
        this.negocios = negocios;
    }

    public List<HorarioAtencion> obtener(UUID negocioId) {
        return horarios.findByNegocioIdOrderByDiaSemanaAscHoraAperturaAsc(negocioId);
    }

    /** Reemplaza la semana completa: se guarda todo el horario nuevo o se conserva el anterior. */
    @Transactional
    public List<HorarioAtencion> reemplazar(UUID negocioId, @NotNull @Valid HorarioDatos datos) {
        // Dos cambios simultáneos del mismo negocio se aplican uno después del otro.
        negocios.bloquear(negocioId).orElseThrow(() -> new RecursoNoEncontradoException("Negocio"));
        horarios.borrarPorNegocio(negocioId);
        horarios.saveAll(datos.tramos().stream()
                .map(t -> new HorarioAtencion(negocioId, t.diaSemana(), t.apertura(), t.cierre()))
                .toList());
        return obtener(negocioId);
    }
}
