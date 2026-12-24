package cl.agendapyme.usuario;

import java.time.Instant;
import java.util.UUID;

/** Datos de un empleado que entrega la API. */
public record EmpleadoRespuesta(
        UUID id, String nombre, String usuario, String email, boolean activo, boolean debeCambiarContrasena, Instant creadoEn) {

    static EmpleadoRespuesta desde(Usuario u) {
        return new EmpleadoRespuesta(
                u.getId(), u.getNombre(), u.getNombreUsuario(), u.getEmail(), u.isActivo(), u.isDebeCambiarContrasena(), u.getCreadoEn());
    }
}
