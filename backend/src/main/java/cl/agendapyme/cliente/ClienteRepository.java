package cl.agendapyme.cliente;

import org.springframework.data.repository.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositorio sin findById: toda búsqueda exige el negocio,
 * para que un negocio nunca pueda leer datos de otro.
 */
public interface ClienteRepository extends Repository<Cliente, UUID> {

    Cliente save(Cliente cliente);

    Optional<Cliente> findByIdAndNegocioId(UUID id, UUID negocioId);

    Optional<Cliente> findByNegocioIdAndRut(UUID negocioId, String rut);

    boolean existsByNegocioIdAndRut(UUID negocioId, String rut);

    List<Cliente> findByNegocioIdOrderByNombreAsc(UUID negocioId);

    List<Cliente> findByNegocioIdAndNombreContainingIgnoreCaseOrderByNombreAsc(UUID negocioId, String nombre);
}
