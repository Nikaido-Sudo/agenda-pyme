package cl.agendapyme.usuario;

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
     * Única consulta sin negocio: al registrarse o iniciar sesión aún no se conoce.
     * El correo es único en todo el sistema y debe venir normalizado.
     */
    @Query("SELECT u FROM Usuario u WHERE lower(u.email) = :email")
    Optional<Usuario> buscarPorEmail(@Param("email") String emailNormalizado);
}
