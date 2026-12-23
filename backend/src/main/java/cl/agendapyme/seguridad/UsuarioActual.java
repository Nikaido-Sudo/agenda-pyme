package cl.agendapyme.seguridad;

import cl.agendapyme.usuario.Rol;

import java.util.UUID;

/**
 * Usuario de la sesión, obtenido de un JWT con firma verificada.
 * Es la única fuente de negocioId en los controladores.
 */
public record UsuarioActual(UUID id, UUID negocioId, Rol rol) {
}
