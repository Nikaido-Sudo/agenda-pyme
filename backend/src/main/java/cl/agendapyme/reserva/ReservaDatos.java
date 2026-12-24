package cl.agendapyme.reserva;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Datos de entrada para crear o modificar una reserva. El término y el precio los calcula el sistema.
 * La versión solo se usa al modificar: es la que tenía la reserva cuando se abrió para editarla.
 */
public record ReservaDatos(
        @NotNull UUID clienteId,
        @NotNull UUID servicioId,
        @NotNull UUID profesionalId,
        @NotNull Instant inicio,
        @Size(max = 500) String notas,
        Boolean confirmarFueraDeHorario,
        @Size(max = 500) String motivo,
        Long version) {

    private static final Instant MINIMO = Instant.parse("2000-01-01T00:00:00Z");
    private static final Instant MAXIMO = Instant.parse("2100-01-01T00:00:00Z");

    public ReservaDatos {
        inicio = inicio == null || !enRango(inicio) ? inicio : inicio.truncatedTo(ChronoUnit.MINUTES);
        notas = limpiar(notas);
        motivo = limpiar(motivo);
    }

    @AssertTrue(message = "La fecha no es válida")
    public boolean isInicioRazonable() {
        return inicio == null || enRango(inicio);
    }

    private static boolean enRango(Instant fecha) {
        return !fecha.isBefore(MINIMO) && fecha.isBefore(MAXIMO);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
