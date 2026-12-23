package cl.agendapyme.servicio;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para crear o actualizar un servicio.
 * Los números son Integer para distinguir un dato omitido (null) de un cero.
 */
public record ServicioDatos(
        @NotBlank @Size(max = 120) String nombre,
        @NotNull @Min(5) @Max(480) Integer duracionMinutos,
        @NotNull @PositiveOrZero Integer precioClp) {

    public ServicioDatos {
        nombre = nombre == null ? null : nombre.strip();
    }
}
