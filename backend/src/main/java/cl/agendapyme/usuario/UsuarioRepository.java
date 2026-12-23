package cl.agendapyme.usuario;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

/** Repositorio sin findById: toda búsqueda exige el negocio, salvo la del inicio de sesión. */
public interface UsuarioRepository extends Repository<Usuario, UUID> {

    Usuario save(Usuario usuario);

    Optional<Usuario> findByIdAndNegocioId(UUID id, UUID negocioId);

    /**
     * Las consultas por correo son las únicas sin negocio: al registrarse o iniciar sesión aún no se conoce.
     * El correo es único en todo el sistema y debe venir normalizado.
     */
    @Query("SELECT u FROM Usuario u WHERE lower(u.email) = :email")
    Optional<Usuario> buscarPorEmail(@Param("email") String emailNormalizado);

    /** Bloquea la fila, para que intentos de inicio de sesión simultáneos se cuenten uno por uno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE lower(u.email) = :email")
    Optional<Usuario> buscarPorEmailParaActualizar(@Param("email") String emailNormalizado);
}
