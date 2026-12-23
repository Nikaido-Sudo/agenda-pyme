package cl.agendapyme.cliente;

import java.time.Instant;
import java.util.UUID;

/** Datos de un cliente que entrega la API. */
public record ClienteRespuesta(
        UUID id,
        String nombre,
        String rut,
        String telefono,
        String email,
        String notas,
        Instant creadoEn,
        Instant actualizadoEn) {

    static ClienteRespuesta desde(Cliente c) {
        return new ClienteRespuesta(c.getId(), c.getNombre(), c.getRut(), c.getTelefono(),
                c.getEmail(), c.getNotas(), c.getCreadoEn(), c.getActualizadoEn());
    }
}
