package cl.agendapyme.horario;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/** Tramo de atención, de entrada y de salida. Día: 1 = lunes, 7 = domingo. Las horas llegan hasta el minuto. */
public record TramoDatos(
        @NotNull @Min(1) @Max(7) Integer diaSemana,
        @NotNull LocalTime apertura,
        @NotNull LocalTime cierre) {

    public TramoDatos {
        apertura = apertura == null ? null : apertura.truncatedTo(ChronoUnit.MINUTES);
        cierre = cierre == null ? null : cierre.truncatedTo(ChronoUnit.MINUTES);
    }

    static TramoDatos desde(HorarioAtencion h) {
        return new TramoDatos(h.getDiaSemana(), h.getHoraApertura(), h.getHoraCierre());
    }

    boolean completo() {
        return diaSemana != null && apertura != null && cierre != null;
    }

    boolean ordenado() {
        return apertura.isBefore(cierre);
    }

    boolean seCruzaCon(TramoDatos otro) {
        return diaSemana.equals(otro.diaSemana) && apertura.isBefore(otro.cierre) && otro.apertura.isBefore(cierre);
    }
}
