package cl.agendapyme;

import cl.agendapyme.cliente.Cliente;
import cl.agendapyme.cliente.ClienteDatos;
import cl.agendapyme.cliente.ClienteService;
import cl.agendapyme.comun.RecursoDuplicadoException;
import cl.agendapyme.comun.RecursoNoEncontradoException;
import cl.agendapyme.servicio.Servicio;
import cl.agendapyme.servicio.ServicioDatos;
import cl.agendapyme.servicio.ServicioService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Verifica que un negocio no puede leer, listar ni modificar datos de otro.
 * No usa @Transactional para que cada lectura venga realmente de la base de datos.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AislamientoNegociosTest {

    private static final ClienteDatos ANA = new ClienteDatos("Ana Rojas", "+56911111111", "ana@example.com", null);
    private static final ClienteDatos BRUNO = new ClienteDatos("Bruno Rojas", "+56922222222", "bruno@example.com", null);
    private static final ServicioDatos CORTE = new ServicioDatos("Corte", 30, 10_000);
    private static final ServicioDatos MASAJE = new ServicioDatos("Masaje", 60, 25_000);

    @Autowired
    private ClienteService clientes;

    @Autowired
    private ServicioService servicios;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID negocioA;
    private UUID negocioB;

    @BeforeEach
    void crearNegocios() {
        negocioA = crearNegocio("Negocio A");
        negocioB = crearNegocio("Negocio B");
    }

    // --- Clientes ---

    @Test
    void elDuenoPuedeLeerYModificarSuCliente() {
        UUID id = clientes.crear(negocioB, BRUNO).getId();

        clientes.actualizar(negocioB, id, ANA);

        Cliente guardado = clientes.obtener(negocioB, id);
        assertThat(guardado.getNombre()).isEqualTo("Ana Rojas");
        assertThat(guardado.getNegocioId()).isEqualTo(negocioB);
    }

    @Test
    void noSePuedeLeerUnClienteDeOtroNegocio() {
        UUID ajeno = clientes.crear(negocioB, BRUNO).getId();

        assertThatThrownBy(() -> clientes.obtener(negocioA, ajeno))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void noSePuedeModificarUnClienteDeOtroNegocio() {
        UUID ajeno = clientes.crear(negocioB, BRUNO).getId();

        assertThatThrownBy(() -> clientes.actualizar(negocioA, ajeno, ANA))
                .isInstanceOf(RecursoNoEncontradoException.class);

        Cliente intacto = clientes.obtener(negocioB, ajeno);
        assertThat(intacto.getNombre()).isEqualTo("Bruno Rojas");
        assertThat(intacto.getEmail()).isEqualTo("bruno@example.com");
    }

    @Test
    void listarYBuscarSoloDevuelvenClientesPropios() {
        UUID propio = clientes.crear(negocioA, ANA).getId();
        clientes.crear(negocioB, BRUNO);

        assertThat(clientes.listar(negocioA)).extracting(Cliente::getId).containsExactly(propio);
        // "Rojas" coincide con los clientes de ambos negocios.
        assertThat(clientes.buscarPorNombre(negocioA, "rojas")).extracting(Cliente::getId).containsExactly(propio);
    }

    // --- Servicios ---

    @Test
    void elDuenoPuedeLeerYModificarSuServicio() {
        UUID id = servicios.crear(negocioB, MASAJE).getId();

        servicios.actualizar(negocioB, id, new ServicioDatos("MASAJE", 45, 20_000));
        servicios.desactivar(negocioB, id);

        Servicio guardado = servicios.obtener(negocioB, id);
        assertThat(guardado.getNombre()).isEqualTo("MASAJE");
        assertThat(guardado.getPrecioClp()).isEqualTo(20_000);
        assertThat(guardado.isActivo()).isFalse();
    }

    @Test
    void noSePuedeLeerUnServicioDeOtroNegocio() {
        UUID ajeno = servicios.crear(negocioB, MASAJE).getId();

        assertThatThrownBy(() -> servicios.obtener(negocioA, ajeno))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void noSePuedeModificarUnServicioDeOtroNegocio() {
        UUID ajeno = servicios.crear(negocioB, MASAJE).getId();

        assertThatThrownBy(() -> servicios.actualizar(negocioA, ajeno, CORTE))
                .isInstanceOf(RecursoNoEncontradoException.class);

        Servicio intacto = servicios.obtener(negocioB, ajeno);
        assertThat(intacto.getNombre()).isEqualTo("Masaje");
        assertThat(intacto.getPrecioClp()).isEqualTo(25_000);
    }

    @Test
    void noSePuedeActivarNiDesactivarUnServicioDeOtroNegocio() {
        UUID activo = servicios.crear(negocioB, MASAJE).getId();
        UUID inactivo = servicios.crear(negocioB, CORTE).getId();
        servicios.desactivar(negocioB, inactivo);

        assertThatThrownBy(() -> servicios.desactivar(negocioA, activo))
                .isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> servicios.activar(negocioA, inactivo))
                .isInstanceOf(RecursoNoEncontradoException.class);

        assertThat(servicios.obtener(negocioB, activo).isActivo()).isTrue();
        assertThat(servicios.obtener(negocioB, inactivo).isActivo()).isFalse();
    }

    @Test
    void losListadosSoloDevuelvenServiciosPropios() {
        UUID propio = servicios.crear(negocioA, CORTE).getId();
        servicios.crear(negocioB, MASAJE);

        assertThat(servicios.listar(negocioA)).extracting(Servicio::getId).containsExactly(propio);
        assertThat(servicios.listarActivos(negocioA)).extracting(Servicio::getId).containsExactly(propio);
    }

    @Test
    void elNombreDeServicioSoloSeRepiteEntreNegociosDistintos() {
        servicios.crear(negocioB, CORTE);

        // El servicio de B no bloquea a A ni le revela que ese nombre existe.
        assertThat(servicios.crear(negocioA, CORTE).getId()).isNotNull();
        assertThatThrownBy(() -> servicios.crear(negocioA, new ServicioDatos("corte", 30, 10_000)))
                .isInstanceOf(RecursoDuplicadoException.class);
    }

    @Test
    void laBaseDeDatosImpideRepetirElNombreAunqueCambienLasMayusculas() {
        insertarServicio(negocioA, "Corte");

        assertThatThrownBy(() -> insertarServicio(negocioA, "CORTE"))
                .isInstanceOf(DuplicateKeyException.class);
        insertarServicio(negocioB, "CORTE");

        assertThat(servicios.listar(negocioA)).extracting(Servicio::getNombre).containsExactly("Corte");
        assertThat(servicios.listar(negocioB)).extracting(Servicio::getNombre).containsExactly("CORTE");
    }

    // --- Reglas comunes ---

    @Test
    void unRecursoAjenoDaElMismoErrorQueUnoInexistente() {
        UUID clienteAjeno = clientes.crear(negocioB, BRUNO).getId();
        UUID servicioAjeno = servicios.crear(negocioB, MASAJE).getId();
        UUID inexistente = UUID.randomUUID();

        assertThat(catchThrowable(() -> clientes.obtener(negocioA, clienteAjeno)))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage(catchThrowable(() -> clientes.obtener(negocioA, inexistente)).getMessage());
        assertThat(catchThrowable(() -> servicios.obtener(negocioA, servicioAjeno)))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage(catchThrowable(() -> servicios.obtener(negocioA, inexistente)).getMessage());
    }

    @Test
    void losServiciosRechazanDatosInvalidos() {
        assertThatThrownBy(() -> clientes.crear(negocioA, new ClienteDatos("  ", null, "no-es-correo", null)))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> servicios.crear(negocioA, new ServicioDatos("Corte", 1, null)))
                .isInstanceOf(ConstraintViolationException.class);

        assertThat(clientes.listar(negocioA)).isEmpty();
        assertThat(servicios.listar(negocioA)).isEmpty();
    }

    /** Inserta sin pasar por ServicioService, para probar solo la base de datos. */
    private void insertarServicio(UUID negocioId, String nombre) {
        jdbc.update("INSERT INTO servicio (negocio_id, nombre, duracion_minutos, precio_clp) VALUES (?, ?, 30, 10000)",
                negocioId, nombre);
    }

    private UUID crearNegocio(String nombre) {
        return jdbc.queryForObject("INSERT INTO negocio (nombre) VALUES (?) RETURNING id", UUID.class, nombre);
    }
}
