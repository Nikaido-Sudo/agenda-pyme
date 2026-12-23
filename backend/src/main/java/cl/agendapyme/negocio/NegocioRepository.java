package cl.agendapyme.negocio;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface NegocioRepository extends Repository<Negocio, UUID> {

    Negocio save(Negocio negocio);

    boolean existsByIdAndActivoTrue(UUID id);

    @Query("SELECT n.nombre FROM Negocio n WHERE n.id = :id")
    Optional<String> buscarNombre(@Param("id") UUID id);
}
