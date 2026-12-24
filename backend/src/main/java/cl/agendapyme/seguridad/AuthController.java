package cl.agendapyme.seguridad;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** El inicio de sesión es el único endpoint público de la API: las empresas se crean desde el servidor. La validación de los datos la hacen los servicios. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AutenticacionService autenticacion;
    private final TokenService tokens;

    public AuthController(AutenticacionService autenticacion, TokenService tokens) {
        this.autenticacion = autenticacion;
        this.tokens = tokens;
    }

    @PostMapping("/login")
    public Sesion iniciarSesion(@RequestBody LoginDatos datos) {
        return tokens.emitir(autenticacion.autenticar(datos));
    }

    /** Disponible sin rol, para quien aún tiene la contraseña inicial. Entrega una sesión nueva: la anterior deja de servir. */
    @PostMapping("/cambiar-contrasena")
    @PreAuthorize("isAuthenticated()")
    public Sesion cambiarContrasena(@AuthenticationPrincipal UsuarioActual usuario,
                                    @RequestBody CambioContrasenaDatos datos) {
        return tokens.emitir(autenticacion.cambiarContrasena(usuario, datos));
    }
}
