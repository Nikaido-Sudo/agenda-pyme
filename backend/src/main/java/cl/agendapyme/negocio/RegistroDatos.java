package cl.agendapyme.negocio;

import cl.agendapyme.comun.ContrasenaSegura;
import cl.agendapyme.usuario.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos de entrada para registrar un negocio y su primer usuario ADMIN. */
public record RegistroDatos(
        @NotBlank @Size(max = 120) String nombreNegocio,
        @NotBlank @Size(max = 120) String nombreUsuario,
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @ContrasenaSegura String contrasena) {

    public RegistroDatos {
        nombreNegocio = nombreNegocio == null ? null : nombreNegocio.strip();
        nombreUsuario = nombreUsuario == null ? null : nombreUsuario.strip();
        email = Usuario.normalizarEmail(email);
    }

    /** Sin la contraseña ni el correo, para que nunca lleguen a un log. */
    @Override
    public String toString() {
        return "RegistroDatos[nombreNegocio=" + nombreNegocio + "]";
    }
}
