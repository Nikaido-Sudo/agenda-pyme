package cl.agendapyme.negocio;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NegocioRepository extends Repository<Negocio, UUID> {

    Negocio save(Negocio negocio);

    /** Para el inicio de sesión y los comandos del servidor. El código debe venir normalizado. */
    Optional<Negocio> findByCodigo(String codigo);

    /** Solo para los comandos del servidor. */
    List<Negocio> findAllByOrderByNombreAsc();

    boolean existsByIdAndActivoTrue(UUID id);

    /** Bloquea la fila hasta el fin de la transacción, para ordenar cambios simultáneos de un mismo negocio. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT n FROM Negocio n WHERE n.id = :id")
    Optional<Negocio> bloquear(@Param("id") UUID id);

    @Query("SELECT n.zonaHoraria FROM Negocio n WHERE n.id = :id")
    Optional<String> buscarZonaHoraria(@Param("id") UUID id);

    @Query("SELECT n.codigo FROM Negocio n WHERE n.id = :id")
    Optional<String> buscarCodigo(@Param("id") UUID id);

    @Query("SELECT n.nombre FROM Negocio n WHERE n.id = :id")
    Optional<String> buscarNombre(@Param("id") UUID id);
}
