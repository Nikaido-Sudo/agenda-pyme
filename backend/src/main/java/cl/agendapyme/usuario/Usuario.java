package cl.agendapyme.usuario;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Cuenta de una persona en un negocio, ADMIN o EMPLEADO. Cada objeto es una fila de la tabla {@code usuario}.
 *
 * <p>También guarda lo necesario para la seguridad del acceso: intentos fallidos, bloqueo, cambio de contraseña
 * pendiente y versión de sesión. No se borra: cuando alguien deja de trabajar en el negocio, se desactiva.
 */
@Entity
@Table(name = "usuario")
public class Usuario {

    /** Igual que el CHECK de la base de datos. */
    public static final String FORMATO_NOMBRE_USUARIO = "[a-z0-9]+([._-][a-z0-9]+)*";
    public static final String MENSAJE_NOMBRE_USUARIO =
            "Usa solo letras sin tilde, números, puntos y guiones, sin espacios";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Negocio al que pertenece. updatable = false: nunca cambia de negocio. */
    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    /** Nombre de la persona, visible en la agenda. No sirve para ingresar. */
    @Column(nullable = false, length = 120)
    private String nombre;

    /** Para iniciar sesión. Es único dentro del negocio. */
    @Column(name = "nombre_usuario", nullable = false, updatable = false, length = 40)
    private String nombreUsuario;

    /** Dato de contacto, opcional. */
    @Column(length = 254)
    private String email;

    /** Hash de la contraseña (BCrypt). La contraseña original no se guarda y no se puede recuperar a partir de él. */
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    /** La base de datos permite un solo ADMIN por negocio. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    /** Una cuenta inactiva no puede ingresar ni atender reservas nuevas. */
    @Column(nullable = false)
    private boolean activo = true;

    /** Contraseñas incorrectas seguidas. Vuelve a 0 al ingresar bien o al bloquearse la cuenta. */
    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos;

    /** Hasta cuándo se rechaza el ingreso. Vacía si la cuenta no se ha bloqueado desde el último ingreso. */
    @Column(name = "bloqueado_hasta")
    private Instant bloqueadoHasta;

    /** Con una contraseña asignada por otra persona es true, y hasta cambiarla no puede hacer nada más. */
    @Column(name = "debe_cambiar_contrasena", nullable = false)
    private boolean debeCambiarContrasena;

    /** Va dentro del token (JWT). Al aumentarla, los tokens emitidos antes dejan de servir. */
    @Column(name = "version_sesion", nullable = false)
    private int versionSesion;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    protected Usuario() {
        // Requerido por JPA
    }

    /** Recibe el hash de la contraseña, nunca la contraseña. */
    public Usuario(UUID negocioId, String nombre, String nombreUsuario, String email,
                   String passwordHash, Rol rol) {
        this.negocioId = negocioId;
        this.nombre = nombre;
        this.nombreUsuario = normalizarNombreUsuario(nombreUsuario);
        this.email = normalizarEmail(email);
        this.passwordHash = passwordHash;
        this.rol = rol;
    }

    /** Se guarda y busca sin espacios alrededor y en minúsculas. */
    public static String normalizarNombreUsuario(String nombreUsuario) {
        return nombreUsuario == null ? null : nombreUsuario.strip().toLowerCase(Locale.ROOT);
    }

    /** Un correo vacío es lo mismo que no tenerlo. */
    public static String normalizarEmail(String email) {
        return email == null || email.isBlank() ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    /** Indica si el bloqueo por intentos fallidos sigue vigente. */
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

    /** Borra los intentos fallidos y el bloqueo ya vencido. */
    public void registrarInicioExitoso() {
        intentosFallidos = 0;
        bloqueadoHasta = null;
    }

    /** Obliga a cambiar la contraseña al ingresar. Se usa cuando la asignó otra persona. */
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

    /** Permite volver a ingresar. Las sesiones anteriores siguen sin servir. */
    public void activar() {
        activo = true;
    }

    /** Invalida las sesiones abiertas, incluso si después se vuelve a activar. */
    public void desactivar() {
        activo = false;
        versionSesion++;
    }

    /** JPA lo llama solo, justo antes de insertar la fila. */
    @PrePersist
    void alCrear() {
        creadoEn = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getNegocioId() { return negocioId; }
    public String getNombre() { return nombre; }
    public String getNombreUsuario() { return nombreUsuario; }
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
