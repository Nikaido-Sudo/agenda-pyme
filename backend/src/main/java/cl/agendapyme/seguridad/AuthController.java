package cl.agendapyme.seguridad;

import cl.agendapyme.negocio.RegistroDatos;
import cl.agendapyme.negocio.RegistroService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Únicos endpoints públicos de la API. La validación de los datos la hacen los servicios. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegistroService registro;
    private final AutenticacionService autenticacion;
    private final TokenService tokens;

    public AuthController(RegistroService registro, AutenticacionService autenticacion, TokenService tokens) {
        this.registro = registro;
        this.autenticacion = autenticacion;
        this.tokens = tokens;
    }

    /** No devuelve token: después de registrarse se inicia sesión. */
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public void registrar(@RequestBody RegistroDatos datos) {
        registro.registrar(datos);
    }

    @PostMapping("/login")
    public Sesion iniciarSesion(@RequestBody LoginDatos datos) {
        return tokens.emitir(autenticacion.autenticar(datos));
    }
}
