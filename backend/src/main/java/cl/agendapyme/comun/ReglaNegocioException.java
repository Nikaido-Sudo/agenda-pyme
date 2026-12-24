package cl.agendapyme.comun;

/** La solicitud es válida, pero una regla del negocio la impide. El código permite a la pantalla saber cuál. */
public class ReglaNegocioException extends RuntimeException {

    private final String codigo;

    public ReglaNegocioException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public String getCodigo() { return codigo; }
}
