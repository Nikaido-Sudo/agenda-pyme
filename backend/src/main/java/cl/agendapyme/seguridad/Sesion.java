package cl.agendapyme.seguridad;

import cl.agendapyme.usuario.Rol;

import java.time.Instant;

/** Respuesta de un inicio de sesión exitoso: el código (empresa) y el nombre (negocio) de su propia empresa. */
public record Sesion(String token, Instant expiraEn, String empresa, String negocio, String nombre, Rol rol, boolean debeCambiarContrasena) {

    @Override
    public String toString() {
        return "Sesion[expiraEn=" + expiraEn + "]";
    }
}
