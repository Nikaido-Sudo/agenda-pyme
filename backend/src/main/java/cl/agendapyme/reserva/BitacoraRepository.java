package cl.agendapyme.reserva;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

/** Solo agrega y lee: la bitácora no se modifica ni se borra. */
public interface BitacoraRepository extends Repository<ReservaBitacora, UUID> {

    ReservaBitacora save(ReservaBitacora registro);

    @Query("""
            SELECT new cl.agendapyme.reserva.BitacoraRespuesta(
                b.accion, b.creadoEn, u.id, u.nombre, b.motivo, b.fueraDeHorario,
                c.nombre, s.nombre, p.nombre, b.inicio, b.fin, b.precioClp, b.estado)
            FROM ReservaBitacora b
            JOIN Usuario u  ON u.id = b.usuarioId     AND u.negocioId = b.negocioId
            JOIN Cliente c  ON c.id = b.clienteId     AND c.negocioId = b.negocioId
            JOIN Servicio s ON s.id = b.servicioId    AND s.negocioId = b.negocioId
            JOIN Usuario p  ON p.id = b.profesionalId AND p.negocioId = b.negocioId
            WHERE b.negocioId = :negocioId AND b.reservaId = :reservaId
            ORDER BY b.creadoEn
            """)
    List<BitacoraRespuesta> listar(@Param("negocioId") UUID negocioId, @Param("reservaId") UUID reservaId);
}
