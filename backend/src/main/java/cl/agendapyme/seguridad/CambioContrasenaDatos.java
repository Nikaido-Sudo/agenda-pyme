package cl.agendapyme.seguridad;

import cl.agendapyme.comun.ContrasenaSegura;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos de entrada para que un usuario cambie su propia contraseña. */
public record CambioContrasenaDatos(
        @NotBlank @Size(max = 200) String actual,
        @NotNull @ContrasenaSegura String nueva) {

    @AssertTrue(message = "La contraseña nueva debe ser distinta de la actual")
    public boolean isNuevaDistinta() {
        return nueva == null || !nueva.equals(actual);
    }

    /** Sin datos, para que las contraseñas nunca lleguen a un log. */
    @Override
    public String toString() {
        return "CambioContrasenaDatos[oculto]";
    }
}
