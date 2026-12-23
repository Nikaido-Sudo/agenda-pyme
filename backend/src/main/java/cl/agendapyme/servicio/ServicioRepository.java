package cl.agendapyme.servicio;

import org.springframework.data.repository.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Repositorio sin findById: toda búsqueda exige el negocio. */
public interface ServicioRepository extends Repository<Servicio, UUID> {

    Servicio save(Servicio servicio);

    Optional<Servicio> findByIdAndNegocioId(UUID id, UUID negocioId);

    List<Servicio> findByNegocioIdOrderByNombreAsc(UUID negocioId);

    List<Servicio> findByNegocioIdAndActivoTrueOrderByNombreAsc(UUID negocioId);

    boolean existsByNegocioIdAndNombreIgnoreCase(UUID negocioId, String nombre);
}
