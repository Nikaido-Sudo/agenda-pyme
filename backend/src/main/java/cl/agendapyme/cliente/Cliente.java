package cl.agendapyme.cliente;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    @Column(nullable = false, length = 120)
    private String nombre;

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

    @Column(name = "eliminado_en")
    private Instant eliminadoEn;

    @Column(name = "eliminado_por")
    private UUID eliminadoPor;

    protected Cliente() {
        // Requerido por JPA
    }

    public Cliente(UUID negocioId, String nombre, String rut, String telefono, String email, String notas) {
        this.negocioId = negocioId;
        actualizar(nombre, rut, telefono, email, notas);
    }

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

    public void restaurar() {
        eliminadoEn = null;
        eliminadoPor = null;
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
