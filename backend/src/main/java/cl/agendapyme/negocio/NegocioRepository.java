package cl.agendapyme.negocio;

import org.springframework.data.repository.Repository;
import java.util.UUID;

public interface NegocioRepository extends Repository<Negocio, UUID> {

    Negocio save(Negocio negocio);

    boolean existsByIdAndActivoTrue(UUID id);
}
