package cl.agendapyme.reserva;

import java.time.Instant;
import java.util.UUID;

/** Una acción de la bitácora: el responsable, la fecha y cómo quedó la reserva. */
public record BitacoraRespuesta(
        AccionReserva accion, Instant fecha,
        UUID usuarioId, String usuarioNombre,
        String motivo, boolean fueraDeHorario,
        String clienteNombre, String servicioNombre, String profesionalNombre,
        Instant inicio, Instant fin, int precioClp, EstadoReserva estado) {
}
