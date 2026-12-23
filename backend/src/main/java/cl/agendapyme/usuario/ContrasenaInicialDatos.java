package cl.agendapyme.usuario;

import cl.agendapyme.comun.ContrasenaSegura;
import jakarta.validation.constraints.NotNull;

/** Contraseña inicial que el ADMIN asigna a un empleado que olvidó la suya. */
public record ContrasenaInicialDatos(@NotNull @ContrasenaSegura String contrasenaInicial) {

    /** Sin datos, para que la contraseña nunca llegue a un log. */
    @Override
    public String toString() {
        return "ContrasenaInicialDatos[oculto]";
    }
}
