package cl.agendapyme.comun;

/** Ya existe un recurso equivalente dentro del mismo negocio. */
public class RecursoDuplicadoException extends RuntimeException {

    public RecursoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
