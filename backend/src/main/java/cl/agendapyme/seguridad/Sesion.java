package cl.agendapyme.seguridad;

import cl.agendapyme.usuario.Rol;

import java.time.Instant;

/** Respuesta de un inicio de sesión exitoso. */
public record Sesion(String token, Instant expiraEn, String nombre, Rol rol, boolean debeCambiarContrasena) {

    @Override
    public String toString() {
        return "Sesion[expiraEn=" + expiraEn + "]";
    }
}
