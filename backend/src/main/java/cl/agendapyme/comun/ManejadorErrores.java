package cl.agendapyme.comun;

import cl.agendapyme.seguridad.CredencialesInvalidasException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.sql.SQLException;
import java.util.Map;
import java.util.TreeMap;

/**
 * Traduce las excepciones a respuestas HTTP sin detalles internos.
 * Las no previstas terminan en un 500 genérico de Spring Boot, sin mensaje ni traza.
 */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final String UNICIDAD_VIOLADA = "23505";
    private static final String TRASLAPE = "23P01";

    /**
     * Errores que detecta Spring: ruta inexistente, id mal escrito, JSON roto, método no permitido.
     * Su texto original nombra rutas, parámetros y tipos internos, así que se reemplaza siempre.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object cuerpo, HttpHeaders encabezados,
                                                             HttpStatusCode estado, WebRequest solicitud) {
        String mensaje = switch (estado.value()) {
            case 404 -> "No encontrado";
            case 405 -> "Acción no permitida";
            default -> estado.is5xxServerError() ? "Ocurrió un error inesperado" : "La solicitud no es válida";
        };
        return super.handleExceptionInternal(e, ProblemDetail.forStatusAndDetail(estado, mensaje),
                encabezados, estado, solicitud);
    }

    @ExceptionHandler
    ProblemDetail noEncontrado(RecursoNoEncontradoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail duplicado(RecursoDuplicadoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail conflicto(ConflictoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail reglaNegocio(ReglaNegocioException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
        problema.setProperty("codigo", e.getCodigo());
        return problema;
    }

    @ExceptionHandler
    ProblemDetail credencialesInvalidas(CredencialesInvalidasException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    /** Incluye el nombre de cada campo inválido y el motivo, nunca el valor recibido. */
    @ExceptionHandler
    ProblemDetail datosInvalidos(ConstraintViolationException e) {
        Map<String, String> errores = new TreeMap<>();
        for (ConstraintViolation<?> violacion : e.getConstraintViolations()) {
            String campo = "";
            for (Path.Node nodo : violacion.getPropertyPath()) {
                campo = nodo.getName();
            }
            errores.putIfAbsent(campo, violacion.getMessage());
        }
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Hay datos inválidos");
        problema.setProperty("errores", errores);
        return problema;
    }

    /** La base rechaza un duplicado o una hora ocupada, también con solicitudes simultáneas. Cualquier otro caso es un error nuestro (500). */
    @ExceptionHandler
    ProblemDetail integridad(DataIntegrityViolationException e) {
        for (Throwable causa = e; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql && UNICIDAD_VIOLADA.equals(sql.getSQLState())) {
                return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Ya existe un registro con esos datos");
            }
            if (causa instanceof SQLException sql && TRASLAPE.equals(sql.getSQLState())) {
                return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Esa hora ya está ocupada");
            }
        }
        throw e;
    }
}
