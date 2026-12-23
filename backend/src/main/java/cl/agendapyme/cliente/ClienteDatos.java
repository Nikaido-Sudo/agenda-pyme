package cl.agendapyme.cliente;

import cl.agendapyme.comun.Rut;
import cl.agendapyme.comun.RutValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para crear o actualizar un cliente.
 * El RUT es opcional y queda siempre en el formato 12345678-5.
 * No incluye el negocio: ese dato nunca lo decide quien envía la solicitud.
 */
public record ClienteDatos(
        @NotBlank @Size(max = 120) String nombre,
        @RutValido String rut,
        @Size(max = 20) String telefono,
        @Email @Size(max = 254) String email,
        @Size(max = 500) String notas) {

    public ClienteDatos {
        nombre = limpiar(nombre);
        rut = Rut.normalizar(rut);
        telefono = limpiar(telefono);
        email = limpiar(email);
        notas = limpiar(notas);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
