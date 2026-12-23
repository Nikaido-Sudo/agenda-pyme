package cl.agendapyme.cliente;

import cl.agendapyme.comun.RecursoNoEncontradoException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

/** Toda operación exige el negocio y solo alcanza los clientes de ese negocio. */
@Service
@Validated
@Transactional(readOnly = true)
public class ClienteService {

    private final ClienteRepository clientes;

    public ClienteService(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    @Transactional
    public Cliente crear(UUID negocioId, @NotNull @Valid ClienteDatos datos) {
        return clientes.save(new Cliente(
                negocioId, datos.nombre(), datos.telefono(), datos.email(), datos.notas()));
    }

    public Cliente obtener(UUID negocioId, UUID clienteId) {
        return clientes.findByIdAndNegocioId(clienteId, negocioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cliente"));
    }

    public List<Cliente> listar(UUID negocioId) {
        return clientes.findByNegocioIdOrderByNombreAsc(negocioId);
    }

    public List<Cliente> buscarPorNombre(UUID negocioId, @NotNull String nombre) {
        return clientes.findByNegocioIdAndNombreContainingIgnoreCaseOrderByNombreAsc(negocioId, nombre.strip());
    }

    @Transactional
    public Cliente actualizar(UUID negocioId, UUID clienteId, @NotNull @Valid ClienteDatos datos) {
        Cliente cliente = obtener(negocioId, clienteId);
        cliente.actualizar(datos.nombre(), datos.telefono(), datos.email(), datos.notas());
        return cliente;
    }
}
