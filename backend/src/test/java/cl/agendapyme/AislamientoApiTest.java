package cl.agendapyme;

import cl.agendapyme.cliente.ClienteDatos;
import cl.agendapyme.cliente.ClienteService;
import cl.agendapyme.negocio.RegistroDatos;
import cl.agendapyme.negocio.RegistroService;
import cl.agendapyme.seguridad.TokenService;
import cl.agendapyme.servicio.ServicioDatos;
import cl.agendapyme.servicio.ServicioService;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/** Aislamiento entre negocios y permisos por rol a través de HTTP. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AislamientoApiTest {

    private static final String CLIENTE = """
            {"nombre":"Cambiado","rut":"11111111-1"}
            """;
    private static final String SERVICIO = """
            {"nombre":"Cambiado","duracionMinutos":30,"precioClp":1}
            """;

    @Autowired
    private WebApplicationContext contexto;
    @Autowired
    private RegistroService registro;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private TokenService tokens;
    @Autowired
    private ClienteService clientes;
    @Autowired
    private ServicioService servicios;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvcTester api;
    private UUID negocioA;
    private UUID negocioB;
    private String adminA;
    private String empleadoA;
    private UUID clienteB;
    private UUID servicioB;

    @BeforeEach
    void preparar() {
        api = MockMvcTester.from(contexto, constructor -> constructor.apply(springSecurity()).build());
        Usuario a = registrar("Negocio A");
        negocioA = a.getNegocioId();
        negocioB = registrar("Negocio B").getNegocioId();
        adminA = tokens.emitir(a).token();
        empleadoA = tokens.emitir(usuarios.save(
                new Usuario(negocioA, "Empleado", correo(), "sin-clave", Rol.EMPLEADO))).token();
        clienteB = clientes.crear(negocioB, new ClienteDatos("Bruno", "22222222-2", null, null, null)).getId();
        servicioB = servicios.crear(negocioB, new ServicioDatos("Masaje", 60, 25_000)).getId();
    }

    @Test
    void unRecursoDeOtroNegocioResponde404() {
        String cliente = "/api/clientes/" + clienteB;
        String servicio = "/api/servicios/" + servicioB;

        assertEstado(HttpStatus.NOT_FOUND, adminA, GET, cliente, null);
        assertEstado(HttpStatus.NOT_FOUND, adminA, PUT, cliente, CLIENTE);
        assertEstado(HttpStatus.NOT_FOUND, adminA, POST, "/api/clientes/buscar-por-rut", "{\"rut\":\"22222222-2\"}");
        assertEstado(HttpStatus.NOT_FOUND, adminA, POST, cliente + "/eliminar", null);
        assertEstado(HttpStatus.NOT_FOUND, adminA, GET, servicio, null);
        assertEstado(HttpStatus.NOT_FOUND, adminA, PUT, servicio, SERVICIO);
        assertEstado(HttpStatus.NOT_FOUND, adminA, POST, servicio + "/activar", null);
        assertEstado(HttpStatus.NOT_FOUND, adminA, POST, servicio + "/desactivar", null);

        assertThat(clientes.obtener(negocioB, clienteB).getNombre()).isEqualTo("Bruno");
        assertThat(servicios.obtener(negocioB, servicioB).getNombre()).isEqualTo("Masaje");
        assertThat(servicios.obtener(negocioB, servicioB).isActivo()).isTrue();
    }

    @Test
    void losListadosNoIncluyenDatosDeOtroNegocio() {
        for (String ruta : new String[]{"/api/clientes", "/api/clientes?nombre=bruno",
                "/api/servicios", "/api/servicios?soloActivos=true"}) {
            assertThat(enviar(adminA, GET, ruta, null)).as(ruta).hasStatusOk().bodyJson().isEqualTo("[]");
        }
    }

    @Test
    void seIgnoraUnNegocioEnviadoEnLaSolicitud() {
        String json = """
                {"nombre":"Intruso","negocioId":"%s"}
                """.formatted(negocioB);

        enviar(adminA, POST, "/api/clientes?negocioId=" + negocioB, json);

        assertThat(clientes.listar(negocioB)).extracting("nombre").containsExactly("Bruno");
        assertThat(clientes.listar(negocioA)).extracting("nombre").doesNotContain("Bruno");
    }

    @Test
    void elEmpleadoAdministraClientesDeSuNegocio() {
        UUID propio = clientes.crear(negocioA, new ClienteDatos("Ana", null, null, null, null)).getId();

        assertEstado(HttpStatus.CREATED, empleadoA, POST, "/api/clientes", "{\"nombre\":\"Carla\"}");
        assertThat(enviar(empleadoA, PUT, "/api/clientes/" + propio, CLIENTE))
                .hasStatusOk().bodyJson().extractingPath("$.rut").isEqualTo("11111111-1");
        assertThat(enviar(empleadoA, POST, "/api/clientes/buscar-por-rut", "{\"rut\":\"11.111.111-1\"}"))
                .hasStatusOk().bodyJson().extractingPath("$.id").isEqualTo(propio.toString());
        assertEstado(HttpStatus.CONFLICT, empleadoA, POST, "/api/clientes", CLIENTE);
        assertEstado(HttpStatus.BAD_REQUEST, empleadoA, POST, "/api/clientes", "{\"nombre\":\"\"}");
    }

    @Test
    void soloElAdminEliminaYRestauraClientes() {
        UUID propio = clientes.crear(negocioA, new ClienteDatos("Ana", "11111111-1", null, null, null)).getId();
        String ruta = "/api/clientes/" + propio;
        String porRut = "{\"rut\":\"11111111-1\"}";
        assertEstado(HttpStatus.FORBIDDEN, empleadoA, POST, ruta + "/eliminar", null);
        assertEstado(HttpStatus.NOT_FOUND, adminA, POST, ruta + "/restaurar", null);

        assertEstado(HttpStatus.NO_CONTENT, adminA, POST, ruta + "/eliminar", null);

        // Para el uso diario es como si no existiera.
        assertThat(enviar(empleadoA, GET, "/api/clientes", null)).hasStatusOk().bodyJson().isEqualTo("[]");
        assertThat(enviar(empleadoA, GET, "/api/clientes?nombre=ana", null)).hasStatusOk().bodyJson().isEqualTo("[]");
        assertEstado(HttpStatus.NOT_FOUND, empleadoA, GET, ruta, null);
        assertEstado(HttpStatus.NOT_FOUND, empleadoA, PUT, ruta, CLIENTE);
        assertEstado(HttpStatus.NOT_FOUND, empleadoA, POST, "/api/clientes/buscar-por-rut", porRut);
        assertEstado(HttpStatus.NOT_FOUND, adminA, POST, ruta + "/eliminar", null);
        // Su RUT sigue reservado, para no duplicarlo.
        assertThat(enviar(empleadoA, POST, "/api/clientes", CLIENTE)).hasStatus(HttpStatus.CONFLICT)
                .bodyJson().extractingPath("$.detail").asString().contains("eliminado");

        assertEstado(HttpStatus.FORBIDDEN, empleadoA, GET, "/api/clientes/eliminados", null);
        assertEstado(HttpStatus.FORBIDDEN, empleadoA, POST, ruta + "/restaurar", null);
        assertThat(enviar(adminA, GET, "/api/clientes/eliminados", null))
                .hasStatusOk().bodyJson().extractingPath("$[*].id").asArray().containsExactly(propio.toString());
        assertEstado(HttpStatus.NO_CONTENT, adminA, POST, ruta + "/restaurar", null);
        assertThat(clientes.obtener(negocioA, propio).getRut()).isEqualTo("11111111-1");
    }

    @Test
    void noSeVenNiRestauranLosClientesEliminadosDeOtroNegocio() {
        UUID adminB = jdbc.queryForObject("SELECT id FROM usuario WHERE negocio_id = ?", UUID.class, negocioB);
        clientes.eliminar(negocioB, adminB, clienteB);

        assertThat(enviar(adminA, GET, "/api/clientes/eliminados", null)).hasStatusOk().bodyJson().isEqualTo("[]");
        assertEstado(HttpStatus.NOT_FOUND, adminA, POST, "/api/clientes/" + clienteB + "/restaurar", null);
        assertThat(clientes.listarEliminados(negocioB)).extracting("id").containsExactly(clienteB);
    }

    @Test
    void soloElAdminAdministraServicios() {
        UUID propio = servicios.crear(negocioA, new ServicioDatos("Corte", 30, 10_000)).getId();
        String ruta = "/api/servicios/" + propio;

        assertEstado(HttpStatus.OK, empleadoA, GET, "/api/servicios", null);
        assertEstado(HttpStatus.OK, empleadoA, GET, ruta, null);
        assertEstado(HttpStatus.FORBIDDEN, empleadoA, POST, "/api/servicios", SERVICIO);
        assertEstado(HttpStatus.FORBIDDEN, empleadoA, PUT, ruta, SERVICIO);
        assertEstado(HttpStatus.FORBIDDEN, empleadoA, POST, ruta + "/desactivar", null);
        assertEstado(HttpStatus.FORBIDDEN, empleadoA, POST, ruta + "/activar", null);
        assertThat(servicios.obtener(negocioA, propio).getNombre()).isEqualTo("Corte");

        assertEstado(HttpStatus.OK, adminA, PUT, ruta, SERVICIO);
        assertEstado(HttpStatus.NO_CONTENT, adminA, POST, ruta + "/desactivar", null);
        assertThat(servicios.obtener(negocioA, propio).isActivo()).isFalse();
        assertEstado(HttpStatus.NO_CONTENT, adminA, POST, ruta + "/activar", null);
        assertEstado(HttpStatus.CREATED, adminA, POST, "/api/servicios",
                "{\"nombre\":\"Nuevo\",\"duracionMinutos\":30,\"precioClp\":5000}");
    }

    @Test
    void losErroresDeSpringNoRevelanDetallesInternos() {
        assertErrorGenerico(GET, "/api/no-existe", null, HttpStatus.NOT_FOUND, "No encontrado");
        assertErrorGenerico(GET, "/api/clientes/no-es-uuid", null, HttpStatus.BAD_REQUEST, "La solicitud no es válida");
        assertErrorGenerico(POST, "/api/clientes", "{roto", HttpStatus.BAD_REQUEST, "La solicitud no es válida");
        assertErrorGenerico(GET, "/api/reservas", null, HttpStatus.BAD_REQUEST, "La solicitud no es válida");
        assertErrorGenerico(PUT, "/api/clientes", CLIENTE, HttpStatus.METHOD_NOT_ALLOWED, "Acción no permitida");
    }

    @Test
    void sinTokenResponde401() {
        assertThat(api.get().uri("/api/clientes")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(api.get().uri("/api/servicios")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private void assertErrorGenerico(HttpMethod metodo, String ruta, String json, HttpStatus estado, String mensaje) {
        MvcTestResult respuesta = enviar(adminA, metodo, ruta, json);
        assertThat(respuesta).as(metodo + " " + ruta).hasStatus(estado)
                .bodyJson().extractingPath("$.detail").isEqualTo(mensaje);
        assertThat(respuesta).bodyText().doesNotContainIgnoringCase("static resource", "exception", "java", "UUID", "parameter");
    }

    private void assertEstado(HttpStatus esperado, String token, HttpMethod metodo, String ruta, String json) {
        assertThat(enviar(token, metodo, ruta, json)).as(metodo + " " + ruta).hasStatus(esperado);
    }

    private MvcTestResult enviar(String token, HttpMethod metodo, String ruta, String json) {
        var solicitud = api.method(metodo).uri(ruta).header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        if (json != null) {
            solicitud = solicitud.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return solicitud.exchange();
    }

    private Usuario registrar(String nombre) {
        return registro.registrar(new RegistroDatos(nombre, "Admin", correo(), "Clave-de-prueba"));
    }

    private static String correo() {
        return UUID.randomUUID() + "@example.com";
    }
}
