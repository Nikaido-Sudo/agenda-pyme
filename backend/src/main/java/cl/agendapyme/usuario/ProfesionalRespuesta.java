package cl.agendapyme.usuario;

import java.util.UUID;

/** Lo justo para elegir quién atiende: sin correo ni otros datos de la cuenta. {@code propio} marca a quien consulta. */
public record ProfesionalRespuesta(UUID id, String nombre, boolean propio) {
}
