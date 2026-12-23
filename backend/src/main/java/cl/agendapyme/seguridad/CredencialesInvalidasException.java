package cl.agendapyme.seguridad;

/**
 * No se pudo iniciar sesión. El mensaje es siempre el mismo, para no revelar
 * si el correo existe ni si la cuenta está bloqueada o inactiva.
 */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException() {
        super("Correo o contraseña incorrectos, o cuenta bloqueada temporalmente");
    }
}
