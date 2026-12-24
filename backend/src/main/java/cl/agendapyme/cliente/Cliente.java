package cl.agendapyme.cliente;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Persona que se atiende en un negocio. Cada objeto es una fila de la tabla {@code cliente}.
 *
 * <p>No tiene setters: los datos cambian solo con {@link #actualizar}, {@link #eliminar} y {@link #restaurar}.
 * La misma persona puede ser cliente de varios negocios, con una fila distinta en cada uno.
 */
@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Negocio al que pertenece. updatable = false: nunca cambia de negocio. */
    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    @Column(nullable = false, length = 120)
    private String nombre;

    /** Opcional, con el formato 12345678-5. La base de datos impide repetirlo dentro del negocio. */
    @Column(length = 10)
    private String rut;

    @Column(length = 20)
    private String telefono;

    @Column(length = 254)
    private String email;

    @Column(length = 500)
    private String notas;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    /** Fecha del eliminado lógico. Vacía significa que el cliente no está eliminado. */
    @Column(name = "eliminado_en")
    private Instant eliminadoEn;

    /** Usuario que lo eliminó. La base de datos exige que esté siempre junto con la fecha. */
    @Column(name = "eliminado_por")
    private UUID eliminadoPor;

    protected Cliente() {
        // Requerido por JPA
    }

    /** Cliente nuevo. El id y las fechas se asignan al guardarlo. */
    public Cliente(UUID negocioId, String nombre, String rut, String telefono, String email, String notas) {
        this.negocioId = negocioId;
        actualizar(nombre, rut, telefono, email, notas);
    }

    /** Reemplaza todos los datos editables. Los opcionales pueden venir en null. */
    public void actualizar(String nombre, String rut, String telefono, String email, String notas) {
        this.nombre = nombre;
        this.rut = rut;
        this.telefono = telefono;
        this.email = email;
        this.notas = notas;
    }

    /** Eliminado lógico: deja de usarse, pero conserva su historial. */
    public void eliminar(UUID usuarioId) {
        eliminadoEn = Instant.now();
        eliminadoPor = usuarioId;
    }

    /** Deshace el eliminado lógico. */
    public void restaurar() {
        eliminadoEn = null;
        eliminadoPor = null;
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
    public String getNombre() { return nombre; }
    public String getRut() { return rut; }
    public String getTelefono() { return telefono; }
    public String getEmail() { return email; }
    public String getNotas() { return notas; }
    public Instant getCreadoEn() { return creadoEn; }
    public Instant getActualizadoEn() { return actualizadoEn; }
    public Instant getEliminadoEn() { return eliminadoEn; }
    public UUID getEliminadoPor() { return eliminadoPor; }
}
