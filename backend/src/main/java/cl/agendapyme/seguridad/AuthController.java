package cl.agendapyme.seguridad;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de acceso: iniciar sesión y cambiar la contraseña propia.
 *
 * <p>El inicio de sesión es el único endpoint público de la API (ver {@link SeguridadConfig}).
 * No hay registro: las empresas se crean desde el servidor.
 *
 * <p>Ambos endpoints trabajan en dos pasos: {@link AutenticacionService} comprueba la contraseña
 * y {@link TokenService} emite el token (JWT) que el frontend envía en las solicitudes siguientes.
 * La validación de los datos la hacen los servicios.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AutenticacionService autenticacion;
    private final TokenService tokens;

    public AuthController(AutenticacionService autenticacion, TokenService tokens) {
        this.autenticacion = autenticacion;
        this.tokens = tokens;
    }

    /**
     * POST /api/auth/login: inicia sesión con empresa, usuario y contraseña.
     * Responde el mismo 401 si la empresa o el usuario no existen, la contraseña es incorrecta o la cuenta
     * está bloqueada o inactiva: así no revela qué cuentas existen.
     */
    @PostMapping("/login")
    public Sesion iniciarSesion(@RequestBody LoginDatos datos) {
        return tokens.emitir(autenticacion.autenticar(datos));
    }

    /**
     * POST /api/auth/cambiar-contrasena: cambia la contraseña de quien tiene la sesión. Exige la actual.
     * Está disponible sin rol, para quien aún tiene la contraseña inicial.
     * Entrega una sesión nueva: la anterior deja de servir.
     */
    @PostMapping("/cambiar-contrasena")
    @PreAuthorize("isAuthenticated()")
    public Sesion cambiarContrasena(@AuthenticationPrincipal UsuarioActual usuario,
                                    @RequestBody CambioContrasenaDatos datos) {
        return tokens.emitir(autenticacion.cambiarContrasena(usuario, datos));
    }
}
