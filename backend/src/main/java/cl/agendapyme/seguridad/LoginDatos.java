package cl.agendapyme.seguridad;

import cl.agendapyme.usuario.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos de entrada del inicio de sesión. */
public record LoginDatos(
        @NotBlank @Size(max = 254) String email,
        @NotBlank @Size(max = 200) String contrasena) {

    public LoginDatos {
        email = Usuario.normalizarEmail(email);
    }

    /** Sin datos, para que las credenciales nunca lleguen a un log. */
    @Override
    public String toString() {
        return "LoginDatos[oculto]";
    }
}
