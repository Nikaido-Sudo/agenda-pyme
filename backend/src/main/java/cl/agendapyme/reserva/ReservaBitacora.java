package cl.agendapyme.reserva;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;
import java.time.Instant;
import java.util.UUID;

/** Registro de auditoría: quién hizo qué y cómo quedó la reserva. No se modifica ni se borra. */
@Entity
@Immutable
@Table(name = "reserva_bitacora")
public class ReservaBitacora {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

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

    @Column(length = 500)
    private String motivo;

    @Column(name = "fuera_de_horario", nullable = false)
    private boolean fueraDeHorario;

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

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    protected ReservaBitacora() {
        // Requerido por JPA
    }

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
