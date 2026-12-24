package cl.agendapyme.usuario;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Repositorio sin findById: toda búsqueda exige el negocio. */
public interface UsuarioRepository extends Repository<Usuario, UUID> {

    Usuario save(Usuario usuario);

    Optional<Usuario> findByIdAndNegocioId(UUID id, UUID negocioId);

    /** Bloquea la fila, para no pisar un cambio de contraseña o un inicio de sesión simultáneo. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findByIdAndNegocioIdAndRol(UUID id, UUID negocioId, Rol rol);

    List<Usuario> findByNegocioIdAndRolOrderByNombreAsc(UUID negocioId, Rol rol);

    List<Usuario> findByNegocioIdAndActivoTrueOrderByNombreAsc(UUID negocioId);

    boolean existsByNegocioIdAndNombreUsuario(UUID negocioId, String nombreUsuario);

    /** Bloquea la fila, para que intentos de inicio de sesión simultáneos se cuenten uno por uno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findByNegocioIdAndNombreUsuario(UUID negocioId, String nombreUsuario);

    /** Solo sirve para el ADMIN, que es único en cada negocio. */
    Optional<Usuario> findByNegocioIdAndRol(UUID negocioId, Rol rol);
}
