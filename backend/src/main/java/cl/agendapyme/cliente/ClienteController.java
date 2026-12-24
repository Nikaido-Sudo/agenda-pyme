package cl.agendapyme.cliente;

import cl.agendapyme.seguridad.UsuarioActual;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** El negocio sale siempre de la sesión. La validación de los datos la hace el servicio. */
@RestController
@RequestMapping("/api/clientes")
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
public class ClienteController {

    private final ClienteService clientes;

    public ClienteController(ClienteService clientes) {
        this.clientes = clientes;
    }

    @GetMapping
    public List<ClienteRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario,
                                         @RequestParam(defaultValue = "") String nombre) {
        List<Cliente> encontrados = nombre.isBlank()
                ? clientes.listar(usuario.negocioId())
                : clientes.buscarPorNombre(usuario.negocioId(), nombre);
        return encontrados.stream().map(ClienteRespuesta::desde).toList();
    }

    @GetMapping("/{id}")
    public ClienteRespuesta obtener(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return ClienteRespuesta.desde(clientes.obtener(usuario.negocioId(), id));
    }

    /** Es POST para que el RUT, un dato personal, no quede en la URL ni en los registros. */
    @PostMapping("/buscar-por-rut")
    public ClienteRespuesta buscarPorRut(@AuthenticationPrincipal UsuarioActual usuario,
                                         @RequestBody BusquedaRut busqueda) {
        return ClienteRespuesta.desde(clientes.buscarPorRut(usuario.negocioId(), busqueda.rut()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteRespuesta crear(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody ClienteDatos datos) {
        return ClienteRespuesta.desde(clientes.crear(usuario.negocioId(), datos));
    }

    @PutMapping("/{id}")
    public ClienteRespuesta actualizar(@AuthenticationPrincipal UsuarioActual usuario,
                                       @PathVariable UUID id, @RequestBody ClienteDatos datos) {
        return ClienteRespuesta.desde(clientes.actualizar(usuario.negocioId(), id, datos));
    }

    @GetMapping("/eliminados")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ClienteEliminadoRespuesta> listarEliminados(@AuthenticationPrincipal UsuarioActual usuario) {
        return clientes.listarEliminados(usuario.negocioId()).stream().map(ClienteEliminadoRespuesta::desde).toList();
    }

    /** Eliminado lógico: la fila y su historial se conservan. */
    @PostMapping("/{id}/eliminar")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        clientes.eliminar(usuario.negocioId(), usuario.id(), id);
    }

    @PostMapping("/{id}/restaurar")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restaurar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        clientes.restaurar(usuario.negocioId(), usuario.id(), id);
    }

    public record BusquedaRut(String rut) {
    }
}
