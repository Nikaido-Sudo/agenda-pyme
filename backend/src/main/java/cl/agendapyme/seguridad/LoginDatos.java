package cl.agendapyme.seguridad;

import cl.agendapyme.negocio.Negocio;
import cl.agendapyme.usuario.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos de entrada del inicio de sesión. La empresa es el código del negocio. */
public record LoginDatos(
        @NotBlank @Size(max = 100) String empresa,
        @NotBlank @Size(max = 100) String usuario,
        @NotBlank @Size(max = 200) String contrasena) {

    public LoginDatos {
        empresa = Negocio.normalizarCodigo(empresa);
        usuario = Usuario.normalizarNombreUsuario(usuario);
    }

    /** Sin datos, para que las credenciales nunca lleguen a un log. */
    @Override
    public String toString() {
        return "LoginDatos[oculto]";
    }
}
