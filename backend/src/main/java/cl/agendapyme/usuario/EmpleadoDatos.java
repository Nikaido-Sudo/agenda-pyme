package cl.agendapyme.usuario;

import cl.agendapyme.comun.ContrasenaSegura;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos de entrada para crear un empleado. El correo es opcional. No incluye el rol ni el negocio: no los decide quien envía la solicitud. */
public record EmpleadoDatos(
        @NotBlank @Size(max = 120) String nombre,
        @NotNull @Size(min = 3, max = 40)
        @Pattern(regexp = Usuario.FORMATO_NOMBRE_USUARIO, message = Usuario.MENSAJE_NOMBRE_USUARIO) String usuario,
        @Email @Size(max = 254) String email,
        @NotNull @ContrasenaSegura String contrasenaInicial) {

    public EmpleadoDatos {
        nombre = nombre == null ? null : nombre.strip();
        usuario = Usuario.normalizarNombreUsuario(usuario);
        email = Usuario.normalizarEmail(email);
    }

    /** Sin datos, para que la contraseña nunca llegue a un log. */
    @Override
    public String toString() {
        return "EmpleadoDatos[oculto]";
    }
}
