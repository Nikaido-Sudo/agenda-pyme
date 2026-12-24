package cl.agendapyme.cliente;

import java.time.Instant;
import java.util.UUID;

/** Lo necesario para reconocer a un cliente eliminado y restaurarlo. */
public record ClienteEliminadoRespuesta(UUID id, String nombre, String rut, Instant eliminadoEn) {

    static ClienteEliminadoRespuesta desde(Cliente c) {
        return new ClienteEliminadoRespuesta(c.getId(), c.getNombre(), c.getRut(), c.getEliminadoEn());
    }
}
