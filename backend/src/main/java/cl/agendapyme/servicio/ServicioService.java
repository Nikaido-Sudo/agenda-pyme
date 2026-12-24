package cl.agendapyme.servicio;

import cl.agendapyme.comun.RecursoDuplicadoException;
import cl.agendapyme.comun.RecursoNoEncontradoException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

/** Reglas de los servicios que ofrece el negocio. Toda operación exige el negocio y solo alcanza los servicios de ese negocio. */
@Service
@Validated
@Transactional(readOnly = true)
public class ServicioService {

    private final ServicioRepository servicios;

    public ServicioService(ServicioRepository servicios) {
        this.servicios = servicios;
    }

    /** Crea un servicio. Su nombre no puede repetirse en el negocio. */
    @Transactional
    public Servicio crear(UUID negocioId, @NotNull @Valid ServicioDatos datos) {
        exigirNombreDisponible(negocioId, datos.nombre());
        return servicios.save(new Servicio(
                negocioId, datos.nombre(), datos.duracionMinutos(), datos.precioClp()));
    }

    /** Busca un servicio del negocio, activo o no, o lanza la excepción que se traduce en un 404. */
    public Servicio obtener(UUID negocioId, UUID servicioId) {
        return servicios.findByIdAndNegocioId(servicioId, negocioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio"));
    }

    /** Todos los servicios, también los desactivados, por orden alfabético. */
    public List<Servicio> listar(UUID negocioId) {
        return servicios.findByNegocioIdOrderByNombreAsc(negocioId);
    }

    /** Solo los servicios que se pueden agendar. */
    public List<Servicio> listarActivos(UUID negocioId) {
        return servicios.findByNegocioIdAndActivoTrueOrderByNombreAsc(negocioId);
    }

    /** Reemplaza los datos del servicio. No llama a save: JPA guarda los cambios al terminar la transacción. */
    @Transactional
    public Servicio actualizar(UUID negocioId, UUID servicioId, @NotNull @Valid ServicioDatos datos) {
        Servicio servicio = obtener(negocioId, servicioId);
        // Si conserva su nombre, el "duplicado" encontrado sería el mismo servicio.
        if (!servicio.getNombre().equalsIgnoreCase(datos.nombre())) {
            exigirNombreDisponible(negocioId, datos.nombre());
        }
        servicio.actualizar(datos.nombre(), datos.duracionMinutos(), datos.precioClp());
        return servicio;
    }

    /** Vuelve a ofrecer el servicio para reservas nuevas. */
    @Transactional
    public void activar(UUID negocioId, UUID servicioId) {
        obtener(negocioId, servicioId).activar();
    }

    /** Deja de ofrecer el servicio, sin tocar las reservas que ya lo usan. */
    @Transactional
    public void desactivar(UUID negocioId, UUID servicioId) {
        obtener(negocioId, servicioId).desactivar();
    }

    /** Rechaza un nombre ya usado en el negocio, sin distinguir mayúsculas. */
    private void exigirNombreDisponible(UUID negocioId, String nombre) {
        if (servicios.existsByNegocioIdAndNombreIgnoreCase(negocioId, nombre)) {
            throw new RecursoDuplicadoException("Ya existe un servicio con ese nombre");
        }
    }
}
