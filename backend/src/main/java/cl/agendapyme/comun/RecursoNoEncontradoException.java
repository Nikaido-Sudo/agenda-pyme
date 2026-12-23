package cl.agendapyme.comun;

/**
 * El recurso no existe o pertenece a otro negocio. Ambos casos se informan
 * igual a propósito, para no revelar la existencia de datos ajenos.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String recurso) {
        super(recurso + " no encontrado");
    }
}
