package cl.agendapyme.reserva;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Repositorio sin findById: toda búsqueda exige el negocio. */
public interface ReservaRepository extends Repository<Reserva, UUID> {

    String RESPUESTA = """
            SELECT new cl.agendapyme.reserva.ReservaRespuesta(
                r.id, c.id, c.nombre, s.id, s.nombre, p.id, p.nombre,
                r.inicio, r.fin, r.precioClp, r.estado, r.notas, r.version)
            FROM Reserva r
            JOIN Cliente c  ON c.id = r.clienteId     AND c.negocioId = r.negocioId
            JOIN Servicio s ON s.id = r.servicioId    AND s.negocioId = r.negocioId
            JOIN Usuario p  ON p.id = r.profesionalId AND p.negocioId = r.negocioId
            WHERE r.negocioId = :negocioId
            """;

    Reserva save(Reserva reserva);

    /** Bloquea la fila, para que dos acciones simultáneas sobre la reserva se apliquen una después de la otra. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reserva> findByIdAndNegocioId(UUID id, UUID negocioId);

    @Query(RESPUESTA + " AND r.id = :id")
    Optional<ReservaRespuesta> buscarRespuesta(@Param("negocioId") UUID negocioId, @Param("id") UUID id);

    @Query(RESPUESTA + " AND r.inicio < :hasta AND r.fin > :desde ORDER BY r.inicio, p.nombre")
    List<ReservaRespuesta> listar(@Param("negocioId") UUID negocioId,
                                  @Param("desde") Instant desde, @Param("hasta") Instant hasta);
}
