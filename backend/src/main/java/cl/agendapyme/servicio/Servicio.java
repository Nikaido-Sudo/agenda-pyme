package cl.agendapyme.servicio;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "servicio")
public class Servicio {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(name = "duracion_minutos", nullable = false)
    private int duracionMinutos;

    @Column(name = "precio_clp", nullable = false)
    private int precioClp;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected Servicio() {
        // Requerido por JPA
    }

    public Servicio(UUID negocioId, String nombre, int duracionMinutos, int precioClp) {
        this.negocioId = negocioId;
        actualizar(nombre, duracionMinutos, precioClp);
    }

    public void actualizar(String nombre, int duracionMinutos, int precioClp) {
        this.nombre = nombre;
        this.duracionMinutos = duracionMinutos;
        this.precioClp = precioClp;
    }

    public void activar() { this.activo = true; }
    public void desactivar() { this.activo = false; }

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
