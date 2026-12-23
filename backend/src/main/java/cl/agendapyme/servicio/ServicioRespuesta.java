package cl.agendapyme.servicio;

import java.util.UUID;

/** Datos de un servicio que entrega la API. */
public record ServicioRespuesta(UUID id, String nombre, int duracionMinutos, int precioClp, boolean activo) {

    static ServicioRespuesta desde(Servicio s) {
        return new ServicioRespuesta(
                s.getId(), s.getNombre(), s.getDuracionMinutos(), s.getPrecioClp(), s.isActivo());
    }
}
