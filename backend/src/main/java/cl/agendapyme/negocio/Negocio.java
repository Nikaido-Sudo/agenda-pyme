package cl.agendapyme.negocio;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "negocio")
public class Negocio {

    /** Igual que el CHECK de la base de datos. */
    public static final String FORMATO_CODIGO = "[a-z0-9]+(-[a-z0-9]+)*";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nombre;

    /** Identifica a la empresa en el inicio de sesión y en su enlace. No es secreto y no cambia. */
    @Column(nullable = false, updatable = false, length = 40)
    private String codigo;

    @Column(name = "zona_horaria", nullable = false, length = 60)
    private String zonaHoraria = "America/Santiago";

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected Negocio() {
        // Requerido por JPA
    }

    public Negocio(String nombre, String codigo) {
        this.nombre = nombre;
        this.codigo = normalizarCodigo(codigo);
    }

    public static String normalizarCodigo(String codigo) {
        return codigo == null ? null : codigo.strip().toLowerCase(Locale.ROOT);
    }

    public void suspender() {
        activo = false;
    }

    public void reactivar() {
        activo = true;
    }

    @PrePersist
    void alCrear() {
        creadoEn = Instant.now();
    }

    public UUID getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCodigo() { return codigo; }
    public String getZonaHoraria() { return zonaHoraria; }
    public boolean isActivo() { return activo; }
    public Instant getCreadoEn() { return creadoEn; }
}
