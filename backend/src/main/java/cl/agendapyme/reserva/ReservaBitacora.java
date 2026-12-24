package cl.agendapyme.reserva;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;
import java.time.Instant;
import java.util.UUID;

/**
 * Registro de auditoría: quién hizo qué y cómo quedó la reserva. Hay una fila por cada acción,
 * en la tabla {@code reserva_bitacora}.
 *
 * <p>No se modifica ni se borra. {@code @Immutable} hace que JPA ignore los cambios,
 * y en la base de datos unos triggers rechazan cualquier UPDATE, DELETE o TRUNCATE.
 *
 * <p>Guarda ids en vez de nombres, para no repetir datos personales. No tiene getters
 * porque se consulta con {@link BitacoraRespuesta}.
 */
@Entity
@Immutable
@Table(name = "reserva_bitacora")
public class ReservaBitacora {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Negocio de la reserva. */
    @Column(name = "negocio_id", nullable = false)
    private UUID negocioId;

    @Column(name = "reserva_id", nullable = false)
    private UUID reservaId;

    /** Responsable de la acción. */
    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccionReserva accion;

    /** Explicación que escribe el ADMIN al registrar o modificar una reserva en el pasado. En los demás casos puede ir vacío. */
    @Column(length = 500)
    private String motivo;

    /** Indica si la reserva quedó fuera del horario de atención vigente al hacer la acción. */
    @Column(name = "fuera_de_horario", nullable = false)
    private boolean fueraDeHorario;

    /** Desde aquí hasta el estado: copia de cómo quedó la reserva después de la acción. */
    @Column(name = "cliente_id", nullable = false)
    private UUID clienteId;

    @Column(name = "servicio_id", nullable = false)
    private UUID servicioId;

    @Column(name = "profesional_id", nullable = false)
    private UUID profesionalId;

    @Column(nullable = false)
    private Instant inicio;

    @Column(nullable = false)
    private Instant fin;

    @Column(name = "precio_clp", nullable = false)
    private int precioClp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado;

    /** Fecha y hora de la acción. */
    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    protected ReservaBitacora() {
        // Requerido por JPA
    }

    /** Registra una acción y copia los datos que tiene la reserva en ese momento. */
    public ReservaBitacora(Reserva reserva, UUID usuarioId, AccionReserva accion, String motivo, boolean fueraDeHorario) {
        this.negocioId = reserva.getNegocioId();
        this.reservaId = reserva.getId();
        this.usuarioId = usuarioId;
        this.accion = accion;
        this.motivo = motivo;
        this.fueraDeHorario = fueraDeHorario;
        this.clienteId = reserva.getClienteId();
        this.servicioId = reserva.getServicioId();
        this.profesionalId = reserva.getProfesionalId();
        this.inicio = reserva.getInicio();
        this.fin = reserva.getFin();
        this.precioClp = reserva.getPrecioClp();
        this.estado = reserva.getEstado();
        this.creadoEn = Instant.now();
    }
}
