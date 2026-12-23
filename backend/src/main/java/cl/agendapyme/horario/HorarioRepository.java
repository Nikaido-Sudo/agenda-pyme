package cl.agendapyme.horario;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

/** Repositorio sin findById: toda operación exige el negocio. */
public interface HorarioRepository extends Repository<HorarioAtencion, UUID> {

    <S extends HorarioAtencion> List<S> saveAll(Iterable<S> tramos);

    List<HorarioAtencion> findByNegocioIdOrderByDiaSemanaAscHoraAperturaAsc(UUID negocioId);

    @Modifying
    @Query("DELETE FROM HorarioAtencion h WHERE h.negocioId = :negocioId")
    void borrarPorNegocio(@Param("negocioId") UUID negocioId);
}
