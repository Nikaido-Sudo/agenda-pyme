package cl.agendapyme.comun;

/** La operación choca con el estado actual de los datos, por ejemplo una hora ya ocupada. */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
