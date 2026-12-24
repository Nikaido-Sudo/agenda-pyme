package cl.agendapyme.negocio;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Empresa que usa el sistema. Cada objeto es una fila de la tabla {@code negocio}.
 *
 * <p>Casi todos los demás datos llevan su id ({@code negocio_id}), que es lo que separa la información de una empresa de la de otra.
 * Se crea, suspende y reactiva solo desde los comandos del servidor.
 */
@Entity
@Table(name = "negocio")
public class Negocio {

    /** Igual que el CHECK de la base de datos. */
    public static final String FORMATO_CODIGO = "[a-z0-9]+(-[a-z0-9]+)*";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Nombre visible para sus usuarios. */
    @Column(nullable = false, length = 120)
    private String nombre;

    /** Identifica a la empresa en el inicio de sesión y en su enlace. No es secreto y no cambia. */
    @Column(nullable = false, updatable = false, length = 40)
    private String codigo;

    /** Zona con la que se interpretan el horario de atención y los días de la agenda. */
    @Column(name = "zona_horaria", nullable = false, length = 60)
    private String zonaHoraria = "America/Santiago";

    /** Con el negocio inactivo, ninguno de sus usuarios puede ingresar ni seguir usando su sesión. */
    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected Negocio() {
        // Requerido por JPA
    }

    /** Negocio nuevo, que queda activo. El id y la fecha se asignan al guardarlo. */
    public Negocio(String nombre, String codigo) {
        this.nombre = nombre;
        this.codigo = normalizarCodigo(codigo);
    }

    /** El código se guarda y se busca sin espacios alrededor y en minúsculas. */
    public static String normalizarCodigo(String codigo) {
        return codigo == null ? null : codigo.strip().toLowerCase(Locale.ROOT);
    }

    /** Corta el acceso de todos sus usuarios sin borrar ningún dato. */
    public void suspender() {
        activo = false;
    }

    /** Devuelve el acceso a los usuarios que estén activos. */
    public void reactivar() {
        activo = true;
    }

    /** JPA lo llama solo, justo antes de insertar la fila. */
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
