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

/**
 * API de los clientes del negocio: buscar, crear, editar, eliminar y restaurar.
 *
 * <p>El controlador solo recibe la solicitud, llama al servicio y arma la respuesta.
 * Las reglas y la validación de los datos están en {@link ClienteService}.
 *
 * <p>El negocio sale siempre de la sesión ({@code usuario.negocioId()}), nunca de la URL ni del cuerpo:
 * así nadie puede pedir datos de otro negocio cambiando un valor en la solicitud.
 *
 * <p>{@code @PreAuthorize} en la clase es el permiso de todos los endpoints. Los que son solo
 * para el ADMIN lo reemplazan con uno propio.
 */
@RestController
@RequestMapping("/api/clientes")
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLEADO')")
public class ClienteController {

    private final ClienteService clientes;

    public ClienteController(ClienteService clientes) {
        this.clientes = clientes;
    }

    /**
     * GET /api/clientes?nombre=ana: lista los clientes por orden alfabético.
     * Con {@code nombre}, solo los que contienen ese texto; sin él, todos. No incluye a los eliminados.
     */
    @GetMapping
    public List<ClienteRespuesta> listar(@AuthenticationPrincipal UsuarioActual usuario,
                                         @RequestParam(defaultValue = "") String nombre) {
        List<Cliente> encontrados = nombre.isBlank()
                ? clientes.listar(usuario.negocioId())
                : clientes.buscarPorNombre(usuario.negocioId(), nombre);
        // La entidad no sale de la API: se convierte a un record con los datos que necesita la pantalla.
        return encontrados.stream().map(ClienteRespuesta::desde).toList();
    }

    /** GET /api/clientes/{id}: datos de un cliente. Responde 404 si no existe, está eliminado o es de otro negocio. */
    @GetMapping("/{id}")
    public ClienteRespuesta obtener(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        return ClienteRespuesta.desde(clientes.obtener(usuario.negocioId(), id));
    }

    /**
     * POST /api/clientes/buscar-por-rut: busca al cliente que tiene ese RUT. Responde 404 si no hay ninguno.
     * Es POST para que el RUT, un dato personal, no quede en la URL ni en los registros.
     */
    @PostMapping("/buscar-por-rut")
    public ClienteRespuesta buscarPorRut(@AuthenticationPrincipal UsuarioActual usuario,
                                         @RequestBody BusquedaRut busqueda) {
        return ClienteRespuesta.desde(clientes.buscarPorRut(usuario.negocioId(), busqueda.rut()));
    }

    /**
     * POST /api/clientes: crea un cliente y responde 201 con sus datos.
     * Responde 400 si hay datos inválidos y 409 si el RUT ya está en uso en el negocio.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteRespuesta crear(@AuthenticationPrincipal UsuarioActual usuario, @RequestBody ClienteDatos datos) {
        return ClienteRespuesta.desde(clientes.crear(usuario.negocioId(), datos));
    }

    /**
     * PUT /api/clientes/{id}: reemplaza todos los datos del cliente por los recibidos.
     * Un dato opcional que no se envía queda vacío. Tiene los mismos errores que crear, más 404 si no existe.
     */
    @PutMapping("/{id}")
    public ClienteRespuesta actualizar(@AuthenticationPrincipal UsuarioActual usuario,
                                       @PathVariable UUID id, @RequestBody ClienteDatos datos) {
        return ClienteRespuesta.desde(clientes.actualizar(usuario.negocioId(), id, datos));
    }

    /** GET /api/clientes/eliminados: lista los clientes eliminados, para poder restaurarlos. Solo ADMIN. */
    @GetMapping("/eliminados")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ClienteEliminadoRespuesta> listarEliminados(@AuthenticationPrincipal UsuarioActual usuario) {
        return clientes.listarEliminados(usuario.negocioId()).stream().map(ClienteEliminadoRespuesta::desde).toList();
    }

    /**
     * POST /api/clientes/{id}/eliminar: elimina al cliente y responde 204, sin contenido. Solo ADMIN.
     * Es un eliminado lógico: la fila y su historial se conservan.
     * Responde 422 (CLIENTE_CON_RESERVAS) si todavía tiene reservas agendadas.
     */
    @PostMapping("/{id}/eliminar")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        clientes.eliminar(usuario.negocioId(), usuario.id(), id);
    }

    /**
     * POST /api/clientes/{id}/restaurar: vuelve a dejar disponible a un cliente eliminado. Solo ADMIN.
     * Responde 404 si el cliente no está eliminado.
     */
    @PostMapping("/{id}/restaurar")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restaurar(@AuthenticationPrincipal UsuarioActual usuario, @PathVariable UUID id) {
        clientes.restaurar(usuario.negocioId(), usuario.id(), id);
    }

    /** Cuerpo de la búsqueda por RUT. */
    public record BusquedaRut(String rut) {
    }
}
