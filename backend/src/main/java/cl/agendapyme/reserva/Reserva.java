package cl.agendapyme.reserva;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Hora agendada para un cliente, con un servicio y un profesional. Cada objeto es una fila de la tabla {@code reserva}.
 *
 * <p>Las reglas para crearla o cambiarla están en {@link ReservaService}. La base de datos agrega dos protecciones:
 * el cliente, el servicio y el profesional deben ser del mismo negocio, y un profesional no puede tener
 * dos reservas que se crucen, salvo que estén canceladas.
 *
 * <p>Guarda los ids de los datos relacionados, no los objetos: así no se cargan de la base sin necesidad.
 */
@Entity
@Table(name = "reserva")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Negocio al que pertenece. updatable = false: nunca cambia de negocio. */
    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    @Column(name = "cliente_id", nullable = false)
    private UUID clienteId;

    @Column(name = "servicio_id", nullable = false)
    private UUID servicioId;

    /** Usuario que atiende, ADMIN o EMPLEADO. */
    @Column(name = "profesional_id", nullable = false)
    private UUID profesionalId;

    @Column(nullable = false)
    private Instant inicio;

    /** Calculado al agendar: el inicio más la duración del servicio. */
    @Column(nullable = false)
    private Instant fin;

    /** Copia del precio al agendar: no cambia si después cambia el del servicio. */
    @Column(name = "precio_clp", nullable = false)
    private int precioClp;

    /** Nace AGENDADA. Se guarda como texto, para que la base sea legible y no dependa del orden del enumerado. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado = EstadoReserva.AGENDADA;

    @Column(length = 500)
    private String notas;

    /** Usuario que la agendó. Puede no ser el que atiende. */
    @Column(name = "creado_por", nullable = false, updatable = false)
    private UUID creadoPor;

    /**
     * JPA la aumenta en cada cambio y rechaza guardar sobre una versión antigua.
     * Así dos personas que editan la misma reserva no se pisan los cambios.
     */
    @Version
    private long version;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    protected Reserva() {
        // Requerido por JPA
    }

    /** Reserva nueva, que queda AGENDADA. El id y las fechas se asignan al guardarla. */
    public Reserva(UUID negocioId, UUID creadoPor, UUID clienteId, UUID servicioId, UUID profesionalId,
                   Instant inicio, Instant fin, int precioClp, String notas) {
        this.negocioId = negocioId;
        this.creadoPor = creadoPor;
        modificar(clienteId, servicioId, profesionalId, inicio, fin, precioClp, notas);
    }

    /** Reemplaza todos los datos editables. No revisa reglas: eso lo hace antes el servicio. */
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

    /** Cambia el estado. Que el cambio esté permitido lo revisa antes el servicio. */
    public void cambiarEstado(EstadoReserva nuevo) {
        this.estado = nuevo;
    }

    /** JPA lo llama solo, justo antes de insertar la fila. */
    @PrePersist
    void alCrear() {
        creadoEn = Instant.now();
        actualizadoEn = creadoEn;
    }

    /** JPA lo llama solo, justo antes de guardar un cambio en la fila. */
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
