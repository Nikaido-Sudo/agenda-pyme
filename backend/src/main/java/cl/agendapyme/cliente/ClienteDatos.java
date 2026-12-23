package cl.agendapyme.cliente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para crear o actualizar un cliente.
 * No incluye el negocio: ese dato nunca lo decide quien envía la solicitud.
 */
public record ClienteDatos(
        @NotBlank @Size(max = 120) String nombre,
        @Size(max = 20) String telefono,
        @Email @Size(max = 254) String email,
        @Size(max = 500) String notas) {

    public ClienteDatos {
        nombre = limpiar(nombre);
        telefono = limpiar(telefono);
        email = limpiar(email);
        notas = limpiar(notas);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
