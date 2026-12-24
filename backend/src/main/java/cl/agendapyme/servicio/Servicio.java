package cl.agendapyme.servicio;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Servicio que ofrece un negocio, con su duración y precio. Cada objeto es una fila de la tabla {@code servicio}.
 *
 * <p>No se borra, porque las reservas lo referencian: cuando deja de ofrecerse, se desactiva.
 */
@Entity
@Table(name = "servicio")
public class Servicio {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Negocio al que pertenece. updatable = false: nunca cambia de negocio. */
    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    /** La base de datos impide repetirlo dentro del negocio, sin distinguir mayúsculas. */
    @Column(nullable = false, length = 120)
    private String nombre;

    /** Con ella se calcula la hora de término de una reserva. La base de datos exige entre 5 y 480 minutos. */
    @Column(name = "duracion_minutos", nullable = false)
    private int duracionMinutos;

    /** En pesos chilenos, sin decimales. Cada reserva guarda su propia copia. */
    @Column(name = "precio_clp", nullable = false)
    private int precioClp;

    /** Un servicio inactivo no se puede elegir en reservas nuevas. */
    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected Servicio() {
        // Requerido por JPA
    }

    /** Servicio nuevo, que queda activo. El id y la fecha se asignan al guardarlo. */
    public Servicio(UUID negocioId, String nombre, int duracionMinutos, int precioClp) {
        this.negocioId = negocioId;
        actualizar(nombre, duracionMinutos, precioClp);
    }

    /** Reemplaza todos los datos editables. */
    public void actualizar(String nombre, int duracionMinutos, int precioClp) {
        this.nombre = nombre;
        this.duracionMinutos = duracionMinutos;
        this.precioClp = precioClp;
    }

    public void activar() { this.activo = true; }
    public void desactivar() { this.activo = false; }

    /** JPA lo llama solo, justo antes de insertar la fila. */
    @PrePersist
    void alCrear() {
        creadoEn = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getNegocioId() { return negocioId; }
    public String getNombre() { return nombre; }
    public int getDuracionMinutos() { return duracionMinutos; }
    public int getPrecioClp() { return precioClp; }
    public boolean isActivo() { return activo; }
    public Instant getCreadoEn() { return creadoEn; }
}
