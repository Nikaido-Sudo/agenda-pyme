package cl.agendapyme.horario;

import cl.agendapyme.comun.RecursoNoEncontradoException;
import cl.agendapyme.negocio.NegocioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

/** Horario semanal del negocio: lo guarda y responde si está abierto en un período, para las reservas. */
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

    /** Tramos de toda la semana, ordenados por día y hora de apertura. */
    public List<HorarioAtencion> obtener(UUID negocioId) {
        return horarios.findByNegocioIdOrderByDiaSemanaAscHoraAperturaAsc(negocioId);
    }

    /** Zona horaria del negocio. Las fechas se guardan como Instant y con ella se convierten a la hora local. */
    public ZoneId zona(UUID negocioId) {
        return negocios.buscarZonaHoraria(negocioId).map(ZoneId::of)
                .orElseThrow(() -> new RecursoNoEncontradoException("Negocio"));
    }

    /** Indica si todo el período cae dentro del horario. Sin un horario configurado no hay límite. */
    public boolean estaAbierto(UUID negocioId, Instant inicio, Instant fin) {
        List<HorarioAtencion> semana = obtener(negocioId);
        if (semana.isEmpty()) {
            return true;
        }
        ZoneId zona = zona(negocioId);
        ZonedDateTime desde = inicio.atZone(zona);
        ZonedDateTime hasta = fin.atZone(zona);
        if (!desde.toLocalDate().equals(hasta.toLocalDate())) {
            return false;
        }
        // Avanza por los tramos del día, que vienen ordenados: dos tramos seguidos cuentan como uno.
        LocalTime cubierto = desde.toLocalTime();
        for (HorarioAtencion tramo : semana) {
            if (tramo.getDiaSemana() == desde.getDayOfWeek().getValue()
                    && !tramo.getHoraApertura().isAfter(cubierto) && tramo.getHoraCierre().isAfter(cubierto)) {
                cubierto = tramo.getHoraCierre();
            }
        }
        return !cubierto.isBefore(hasta.toLocalTime());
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
