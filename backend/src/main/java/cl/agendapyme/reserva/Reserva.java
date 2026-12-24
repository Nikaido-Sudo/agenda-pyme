package cl.agendapyme.reserva;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reserva")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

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

    /** Copia del precio al agendar: no cambia si después cambia el del servicio. */
    @Column(name = "precio_clp", nullable = false)
    private int precioClp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado = EstadoReserva.AGENDADA;

    @Column(length = 500)
    private String notas;

    @Column(name = "creado_por", nullable = false, updatable = false)
    private UUID creadoPor;

    @Version
    private long version;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    protected Reserva() {
        // Requerido por JPA
    }

    public Reserva(UUID negocioId, UUID creadoPor, UUID clienteId, UUID servicioId, UUID profesionalId,
                   Instant inicio, Instant fin, int precioClp, String notas) {
        this.negocioId = negocioId;
        this.creadoPor = creadoPor;
        modificar(clienteId, servicioId, profesionalId, inicio, fin, precioClp, notas);
    }

    public void modificar(UUID clienteId, UUID servicioId, UUID profesionalId,
                          Instant inicio, Instant fin, int precioClp, String notas) {
        this.clienteId = clienteId;
        this.servicioId = servicioId;
        this.profesionalId = profesionalId;
        this.inicio = inicio;
        this.fin = fin;
        this.precioClp = precioClp;
        this.notas = notas;
    }

    public void cambiarEstado(EstadoReserva nuevo) {
        this.estado = nuevo;
    }

    @PrePersist
    void alCrear() {
        creadoEn = Instant.now();
        actualizadoEn = creadoEn;
    }

    @PreUpdate
    void alActualizar() {
        actualizadoEn = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getNegocioId() { return negocioId; }
    public UUID getClienteId() { return clienteId; }
    public UUID getServicioId() { return servicioId; }
    public UUID getProfesionalId() { return profesionalId; }
    public Instant getInicio() { return inicio; }
    public Instant getFin() { return fin; }
    public int getPrecioClp() { return precioClp; }
    public EstadoReserva getEstado() { return estado; }
    public String getNotas() { return notas; }
    public UUID getCreadoPor() { return creadoPor; }
    public long getVersion() { return version; }
    public Instant getCreadoEn() { return creadoEn; }
    public Instant getActualizadoEn() { return actualizadoEn; }
}
