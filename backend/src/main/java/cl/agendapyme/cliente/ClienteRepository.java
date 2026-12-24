package cl.agendapyme.cliente;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositorio sin findById: toda búsqueda exige el negocio,
 * para que un negocio nunca pueda leer datos de otro. Salvo que se indique, excluye a los eliminados.
 */
public interface ClienteRepository extends Repository<Cliente, UUID> {

    Cliente save(Cliente cliente);

    Optional<Cliente> findByIdAndNegocioIdAndEliminadoEnIsNull(UUID id, UUID negocioId);

    Optional<Cliente> findByNegocioIdAndRutAndEliminadoEnIsNull(UUID negocioId, String rut);

    /** Incluye a los eliminados: su RUT sigue reservado para poder restaurarlos. */
    Optional<Cliente> findByNegocioIdAndRut(UUID negocioId, String rut);

    List<Cliente> findByNegocioIdAndEliminadoEnIsNullOrderByNombreAsc(UUID negocioId);

    List<Cliente> findByNegocioIdAndEliminadoEnIsNullAndNombreContainingIgnoreCaseOrderByNombreAsc(UUID negocioId, String nombre);

    List<Cliente> findByNegocioIdAndEliminadoEnIsNotNullOrderByNombreAsc(UUID negocioId);

    /** Bloqueo compartido: varias reservas a la vez sí, pero ninguna mientras se elimina al cliente. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT c FROM Cliente c WHERE c.id = :id AND c.negocioId = :negocioId AND c.eliminadoEn IS NULL")
    Optional<Cliente> bloquearParaReservar(@Param("id") UUID id, @Param("negocioId") UUID negocioId);

    /** Bloqueo exclusivo, para eliminar o restaurar. Incluye a los eliminados. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cliente c WHERE c.id = :id AND c.negocioId = :negocioId")
    Optional<Cliente> bloquear(@Param("id") UUID id, @Param("negocioId") UUID negocioId);

    /** Inicio de cada reserva que sigue agendada, de la más antigua a la más nueva. */
    @Query("""
            SELECT r.inicio FROM Reserva r
            WHERE r.clienteId = :id AND r.negocioId = :negocioId
              AND r.estado = cl.agendapyme.reserva.EstadoReserva.AGENDADA
            ORDER BY r.inicio
            """)
    List<Instant> buscarReservasAgendadas(@Param("id") UUID id, @Param("negocioId") UUID negocioId);
}
