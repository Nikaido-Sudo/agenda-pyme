package cl.agendapyme.negocio;

import cl.agendapyme.usuario.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos para crear una empresa y su ADMIN. El correo del ADMIN es opcional. */
public record NegocioDatos(
        @NotBlank @Size(max = 120) String nombre,
        @NotNull @Size(min = 3, max = 40)
        @Pattern(regexp = Negocio.FORMATO_CODIGO, message = "Usa solo letras minúsculas sin tilde, números y guiones") String codigo,
        @NotBlank @Size(max = 120) String nombreAdmin,
        @NotNull @Size(min = 3, max = 40)
        @Pattern(regexp = Usuario.FORMATO_NOMBRE_USUARIO, message = Usuario.MENSAJE_NOMBRE_USUARIO) String usuarioAdmin,
        @Email @Size(max = 254) String emailAdmin) {

    public NegocioDatos {
        nombre = nombre == null ? null : nombre.strip();
        codigo = Negocio.normalizarCodigo(codigo);
        nombreAdmin = nombreAdmin == null ? null : nombreAdmin.strip();
        usuarioAdmin = Usuario.normalizarNombreUsuario(usuarioAdmin);
        emailAdmin = Usuario.normalizarEmail(emailAdmin);
    }

    /** Sin los datos del ADMIN, para que nunca lleguen a un log. */
    @Override
    public String toString() {
        return "NegocioDatos[codigo=" + codigo + "]";
    }
}
