package cl.agendapyme.reserva;

import java.time.Instant;
import java.util.UUID;

/** Datos de una reserva que entrega la API, con los nombres que necesita la agenda. */
public record ReservaRespuesta(
        UUID id,
        UUID clienteId, String clienteNombre,
        UUID servicioId, String servicioNombre,
        UUID profesionalId, String profesionalNombre,
        Instant inicio, Instant fin,
        int precioClp, EstadoReserva estado, String notas, long version) {
}
