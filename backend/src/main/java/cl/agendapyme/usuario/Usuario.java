package cl.agendapyme.usuario;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos;

    @Column(name = "bloqueado_hasta")
    private Instant bloqueadoHasta;

    @Column(name = "debe_cambiar_contrasena", nullable = false)
    private boolean debeCambiarContrasena;

    @Column(name = "version_sesion", nullable = false)
    private int versionSesion;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected Usuario() {
        // Requerido por JPA
    }

    /** Recibe el hash de la contraseña, nunca la contraseña. */
    public Usuario(UUID negocioId, String nombre, String email, String passwordHash, Rol rol) {
        this.negocioId = negocioId;
        this.nombre = nombre;
        this.email = normalizarEmail(email);
        this.passwordHash = passwordHash;
        this.rol = rol;
    }

    /** Los correos se guardan y buscan sin espacios y en minúsculas. */
    public static String normalizarEmail(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    public boolean estaBloqueado(Instant ahora) {
        return bloqueadoHasta != null && ahora.isBefore(bloqueadoHasta);
    }

    /** Al llegar al máximo bloquea la cuenta y reinicia el contador para cuando termine el bloqueo. */
    public void registrarIntentoFallido(Instant ahora, int maximoIntentos, Duration duracionBloqueo) {
        intentosFallidos++;
        if (intentosFallidos >= maximoIntentos) {
            bloqueadoHasta = ahora.plus(duracionBloqueo);
            intentosFallidos = 0;
        }
    }

    public void registrarInicioExitoso() {
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    public void exigirCambioContrasena() {
        debeCambiarContrasena = true;
    }

    /** Recibe el hash. Invalida las sesiones abiertas con la contraseña anterior. */
    public void cambiarContrasena(String nuevoHash) {
        passwordHash = nuevoHash;
        debeCambiarContrasena = false;
        versionSesion++;
    }

    /** Para quien olvidó su contraseña: recibe el hash de una temporal, que deberá cambiar, y levanta el bloqueo. */
    public void restablecerContrasena(String hashTemporal) {
        cambiarContrasena(hashTemporal);
        exigirCambioContrasena();
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    public void activar() {
        activo = true;
    }

    /** Invalida las sesiones abiertas, incluso si después se vuelve a activar. */
    public void desactivar() {
        activo = false;
        versionSesion++;
    }

    @PrePersist
    void alCrear() {
        creadoEn = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getNegocioId() { return negocioId; }
    public String getNombre() { return nombre; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Rol getRol() { return rol; }
    public boolean isActivo() { return activo; }
    public int getIntentosFallidos() { return intentosFallidos; }
    public Instant getBloqueadoHasta() { return bloqueadoHasta; }
    public boolean isDebeCambiarContrasena() { return debeCambiarContrasena; }
    public int getVersionSesion() { return versionSesion; }
    public Instant getCreadoEn() { return creadoEn; }
}
