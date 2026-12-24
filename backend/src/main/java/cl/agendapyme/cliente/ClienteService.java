package cl.agendapyme.cliente;

import cl.agendapyme.comun.RecursoDuplicadoException;
import cl.agendapyme.comun.RecursoNoEncontradoException;
import cl.agendapyme.comun.ReglaNegocioException;
import cl.agendapyme.comun.Rut;
import cl.agendapyme.comun.RutValido;
import cl.agendapyme.horario.HorarioService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Reglas de los clientes. Toda operación exige el negocio y solo alcanza los clientes de ese negocio.
 * Los eliminados se tratan como inexistentes.
 *
 * <p>{@code @Validated} revisa los datos marcados con {@code @Valid} antes de entrar a cada método.
 * Las transacciones son de solo lectura, salvo en los métodos que modifican, que llevan su propio {@code @Transactional}.
 */
@Service
@Validated
@Transactional(readOnly = true)
public class ClienteService {

    private static final Logger log = LoggerFactory.getLogger(ClienteService.class);
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final ClienteRepository clientes;
    private final HorarioService horarios;

    public ClienteService(ClienteRepository clientes, HorarioService horarios) {
        this.clientes = clientes;
        this.horarios = horarios;
    }

    /** Crea un cliente. El RUT es opcional, pero si viene no puede estar en uso en el negocio. */
    @Transactional
    public Cliente crear(UUID negocioId, @NotNull @Valid ClienteDatos datos) {
        exigirRutDisponible(negocioId, datos.rut());
        return clientes.save(new Cliente(
                negocioId, datos.nombre(), datos.rut(), datos.telefono(), datos.email(), datos.notas()));
    }

    /** Busca un cliente no eliminado del negocio, o lanza la excepción que se traduce en un 404. */
    public Cliente obtener(UUID negocioId, UUID clienteId) {
        return clientes.findByIdAndNegocioIdAndEliminadoEnIsNull(clienteId, negocioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente"));
    }

    /** Asegura que el cliente exista y no se elimine hasta que termine la transacción de la reserva. */
    @Transactional
    public void exigirParaReservar(UUID negocioId, UUID clienteId) {
        clientes.bloquearParaReservar(clienteId, negocioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente"));
    }

    /** Acepta el RUT con o sin puntos y guion. */
    public Cliente buscarPorRut(UUID negocioId, @NotBlank @RutValido String rut) {
        return clientes.findByNegocioIdAndRutAndEliminadoEnIsNull(negocioId, Rut.normalizar(rut))
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente"));
    }

    /** Todos los clientes no eliminados, por orden alfabético. */
    public List<Cliente> listar(UUID negocioId) {
        return clientes.findByNegocioIdAndEliminadoEnIsNullOrderByNombreAsc(negocioId);
    }

    /** Clientes no eliminados cuyo nombre contiene el texto, sin distinguir mayúsculas. */
    public List<Cliente> buscarPorNombre(UUID negocioId, @NotNull String nombre) {
        return clientes.findByNegocioIdAndEliminadoEnIsNullAndNombreContainingIgnoreCaseOrderByNombreAsc(negocioId, nombre.strip());
    }

    /** Reemplaza los datos del cliente. No llama a save: JPA guarda los cambios al terminar la transacción. */
    @Transactional
    public Cliente actualizar(UUID negocioId, UUID clienteId, @NotNull @Valid ClienteDatos datos) {
        Cliente cliente = obtener(negocioId, clienteId);
        // Si conserva su RUT, el "duplicado" encontrado sería el mismo cliente.
        if (!Objects.equals(cliente.getRut(), datos.rut())) {
            exigirRutDisponible(negocioId, datos.rut());
        }
        cliente.actualizar(datos.nombre(), datos.rut(), datos.telefono(), datos.email(), datos.notas());
        return cliente;
    }

    /** Solo los eliminados, para que el ADMIN pueda restaurarlos. */
    public List<Cliente> listarEliminados(UUID negocioId) {
        return clientes.findByNegocioIdAndEliminadoEnIsNotNullOrderByNombreAsc(negocioId);
    }

    /** Eliminado lógico. No se permite con reservas agendadas, para no liberar horas sin querer. */
    @Transactional
    public void eliminar(UUID negocioId, UUID usuarioId, UUID clienteId) {
        Cliente cliente = bloquear(negocioId, clienteId, false);
        List<Instant> agendadas = clientes.buscarReservasAgendadas(clienteId, negocioId);
        if (!agendadas.isEmpty()) {
            String dia = DIA.format(agendadas.getFirst().atZone(horarios.zona(negocioId)));
            throw new ReglaNegocioException("CLIENTE_CON_RESERVAS", agendadas.size() == 1
                    ? "Tiene una reserva agendada para el " + dia + ". Ciérrala antes de eliminar al cliente"
                    : "Tiene " + agendadas.size() + " reservas agendadas, la primera para el " + dia
                            + ". Ciérralas antes de eliminar al cliente");
        }
        cliente.eliminar(usuarioId);
        log.info("Cliente eliminado: cliente={}, usuario={}, negocio={}", clienteId, usuarioId, negocioId);
    }

    /** Deshace el eliminado lógico: el cliente vuelve a aparecer y se puede agendar. */
    @Transactional
    public void restaurar(UUID negocioId, UUID usuarioId, UUID clienteId) {
        bloquear(negocioId, clienteId, true).restaurar();
        log.info("Cliente restaurado: cliente={}, usuario={}, negocio={}", clienteId, usuarioId, negocioId);
    }

    /**
     * Busca al cliente y bloquea su fila hasta el fin de la transacción, para que nadie agende con él mientras tanto.
     * {@code eliminado} indica en qué estado debe estar; en el otro se trata como inexistente.
     */
    private Cliente bloquear(UUID negocioId, UUID clienteId, boolean eliminado) {
        return clientes.bloquear(clienteId, negocioId)
                .filter(c -> (c.getEliminadoEn() != null) == eliminado)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente"));
    }

    /** Rechaza un RUT ya usado en el negocio, también si es de un cliente eliminado: así se puede restaurar sin choques. */
    private void exigirRutDisponible(UUID negocioId, String rut) {
        if (rut == null) {
            return;
        }
        clientes.findByNegocioIdAndRut(negocioId, rut).ifPresent(existente -> {
            throw new RecursoDuplicadoException(existente.getEliminadoEn() == null
                    ? "Ya existe un cliente con ese RUT"
                    : "Ese RUT es de un cliente eliminado. El administrador puede restaurarlo");
        });
    }
}
