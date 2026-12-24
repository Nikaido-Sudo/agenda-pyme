package cl.agendapyme;

import cl.agendapyme.cliente.ClienteDatos;
import cl.agendapyme.cliente.ClienteService;
import cl.agendapyme.horario.HorarioDatos;
import cl.agendapyme.horario.HorarioService;
import cl.agendapyme.horario.TramoDatos;
import cl.agendapyme.negocio.RegistroDatos;
import cl.agendapyme.negocio.RegistroService;
import cl.agendapyme.seguridad.TokenService;
import cl.agendapyme.servicio.ServicioDatos;
import cl.agendapyme.servicio.ServicioService;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/** Reglas de las reservas, bitácora y aislamiento entre negocios a través de HTTP. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ReservasApiTest {

    private static final ZoneId SANTIAGO = ZoneId.of("America/Santiago");
    /** Un lunes futuro. El horario de prueba es lunes de 9:00 a 13:00 y de 15:00 a 19:00. */
    private static final LocalDate LUNES = LocalDate.now(SANTIAGO).plusWeeks(1)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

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
    private HorarioService horarios;
    @Autowired
    private JdbcTemplate jdbc;

    private MockMvcTester api;
    private Negocio a;

    /** Un negocio con su ADMIN, un empleado, un cliente y un servicio de 60 minutos. */
    private record Negocio(UUID id, UUID adminId, String admin, UUID empleadoId, String empleado,
                           UUID cliente, UUID servicio) {
    }

    @BeforeEach
    void preparar() {
        api = MockMvcTester.from(contexto, constructor -> constructor.apply(springSecurity()).build());
        a = crearNegocio();
        horarios.reemplazar(a.id(), new HorarioDatos(List.of(
                new TramoDatos(1, LocalTime.of(9, 0), LocalTime.of(13, 0)),
                new TramoDatos(1, LocalTime.of(15, 0), LocalTime.of(19, 0)))));
    }

    // --- Reglas ---

    @Test
    void elEmpleadoAgendaDentroDelHorarioYElSistemaCalculaTerminoYPrecio() {
        MvcTestResult creada = crear(a.empleado(), lunes(10, 0), "");

        assertThat(creada).hasStatus(HttpStatus.CREATED);
        assertThat(creada).bodyJson().extractingPath("$.fin").isEqualTo(lunes(11, 0).toString());
        assertThat(creada).bodyJson().extractingPath("$.precioClp").isEqualTo(10_000);
        assertThat(creada).bodyJson().extractingPath("$.estado").isEqualTo("AGENDADA");
        // El período completo debe caber: hasta el cierre exacto sí, un minuto más no.
        assertThat(crear(a.empleado(), lunes(12, 0), "")).hasStatus(HttpStatus.CREATED);
        assertRegla(crear(a.empleado(), lunes(18, 1), ""), "FUERA_DE_HORARIO");
        assertRegla(crear(a.empleado(), lunes(13, 0), ""), "FUERA_DE_HORARIO");
    }

    @Test
    void fueraDeHorarioSoloElAdminYConfirmando() {
        String confirmar = ",\"confirmarFueraDeHorario\":true";

        assertRegla(crear(a.empleado(), lunes(21, 0), confirmar), "FUERA_DE_HORARIO");
        assertRegla(crear(a.admin(), lunes(21, 0), ""), "CONFIRMAR_FUERA_DE_HORARIO");
        MvcTestResult creada = crear(a.admin(), lunes(21, 0), confirmar);
        assertThat(creada).hasStatus(HttpStatus.CREATED);
        assertThat(bitacora(a.admin(), id(creada))).bodyJson().extractingPath("$[0].fueraDeHorario").isEqualTo(true);

        // El empleado puede corregir las notas sin mover la hora ya autorizada.
        assertThat(modificar(a.empleado(), creada, lunes(21, 0), ",\"notas\":\"Trae foto\"")).hasStatusOk();
    }

    @Test
    void sinHorarioConfiguradoNoHayLimite() {
        horarios.reemplazar(a.id(), new HorarioDatos(List.of()));

        assertThat(crear(a.empleado(), lunes(21, 0), "")).hasStatus(HttpStatus.CREATED);
    }

    @Test
    void enElPasadoSoloElAdminYConMotivo() {
        horarios.reemplazar(a.id(), new HorarioDatos(List.of()));
        Instant ayer = Instant.now().minusSeconds(86_400);

        assertRegla(crear(a.empleado(), ayer, ",\"motivo\":\"Llegó sin hora\""), "EN_EL_PASADO");
        assertRegla(crear(a.admin(), ayer, ""), "MOTIVO_REQUERIDO");
        assertRegla(crear(a.admin(), ayer, ",\"motivo\":\"  \""), "MOTIVO_REQUERIDO");
        MvcTestResult creada = crear(a.admin(), ayer, ",\"motivo\":\"Llegó sin hora\"");

        assertThat(creada).hasStatus(HttpStatus.CREATED);
        assertThat(bitacora(a.admin(), id(creada))).bodyJson().extractingPath("$[0].motivo").isEqualTo("Llegó sin hora");
        // Mover al futuro una reserva que ya pasó también cambia el historial.
        assertRegla(modificar(a.empleado(), creada, lunes(10, 0), ""), "EN_EL_PASADO");
    }

    @Test
    void hayQuinceMinutosDeToleranciaParaQuienLlegaSinHora() {
        horarios.reemplazar(a.id(), new HorarioDatos(List.of()));
        Instant ahora = Instant.now();

        assertRegla(crear(a.empleado(), ahora.minusSeconds(17 * 60), ""), "EN_EL_PASADO");
        assertRegla(crear(a.admin(), ahora.minusSeconds(17 * 60), ""), "MOTIVO_REQUERIDO");
        MvcTestResult reciente = crear(a.empleado(), ahora.minusSeconds(13 * 60), "");

        assertThat(reciente).hasStatus(HttpStatus.CREATED);
        // También se puede mover la hora de quien llega atrasado.
        assertThat(modificar(a.empleado(), reciente, ahora.plusSeconds(10 * 60), "")).hasStatusOk();
    }

    @Test
    void unProfesionalNoTieneDosReservasALaVezYCancelarLiberaLaHora() {
        MvcTestResult primera = crear(a.empleado(), lunes(10, 0), "");

        assertThat(crear(a.admin(), lunes(10, 30), "")).hasStatus(HttpStatus.CONFLICT);
        assertThat(crear(a.empleado(), lunes(11, 0), "")).hasStatus(HttpStatus.CREATED);
        assertThat(enviar(a.empleado(), POST, ruta(primera) + "/cancelar", null)).hasStatusOk();
        assertThat(crear(a.empleado(), lunes(10, 0), "")).hasStatus(HttpStatus.CREATED);
    }

    @Test
    void dosPersonasNoTomanLaMismaHoraALaVez() throws Exception {
        Callable<Integer> intento = () -> crear(a.empleado(), lunes(10, 0), "").getResponse().getStatus();
        List<Integer> estados = new ArrayList<>();
        try (var hilos = Executors.newFixedThreadPool(4)) {
            for (var resultado : hilos.invokeAll(Collections.nCopies(4, intento))) {
                estados.add(resultado.get());
            }
        }

        assertThat(estados).containsExactlyInAnyOrder(201, 409, 409, 409);
        // Los intentos rechazados tampoco dejan rastro en la bitácora.
        assertThat(jdbc.queryForObject("SELECT count(*) FROM reserva_bitacora WHERE negocio_id = ?", Integer.class, a.id()))
                .isEqualTo(1);
    }

    @Test
    void elPrecioAcordadoNoCambiaSiDespuesCambiaElDelServicio() {
        MvcTestResult creada = crear(a.empleado(), lunes(10, 0), "");
        servicios.actualizar(a.id(), a.servicio(), new ServicioDatos("Corte", 30, 99_000));

        MvcTestResult movida = modificar(a.empleado(), creada, lunes(16, 0), "");

        assertThat(movida).hasStatusOk().bodyJson().extractingPath("$.precioClp").isEqualTo(10_000);
        assertThat(movida).bodyJson().extractingPath("$.fin").isEqualTo(lunes(17, 0).toString());
    }

    @Test
    void unaEdicionConDatosAntiguosResponde409() {
        MvcTestResult original = crear(a.empleado(), lunes(10, 0), "");
        assertThat(modificar(a.empleado(), original, lunes(11, 0), "")).hasStatusOk();

        assertThat(modificar(a.admin(), original, lunes(12, 0), "")).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void unaReservaCerradaNoVuelveACambiarYNoSeCompletaAntesDeEmpezar() {
        MvcTestResult futura = crear(a.empleado(), lunes(10, 0), "");
        assertRegla(enviar(a.empleado(), POST, ruta(futura) + "/completar", null), "AUN_NO_COMIENZA");
        assertRegla(enviar(a.empleado(), POST, ruta(futura) + "/no-asistio", null), "AUN_NO_COMIENZA");

        horarios.reemplazar(a.id(), new HorarioDatos(List.of()));
        MvcTestResult pasada = crear(a.admin(), Instant.now().minusSeconds(86_400), ",\"motivo\":\"Olvido\"");
        assertThat(enviar(a.empleado(), POST, ruta(pasada) + "/completar", null))
                .hasStatusOk().bodyJson().extractingPath("$.estado").isEqualTo("COMPLETADA");
        assertThat(enviar(a.admin(), POST, ruta(pasada) + "/cancelar", null)).hasStatus(HttpStatus.CONFLICT);
        assertThat(enviar(a.admin(), POST, ruta(pasada) + "/no-asistio", null)).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void validaLosDatosYElServicioActivo() {
        assertThat(enviar(a.admin(), POST, "/api/reservas", "{}")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(crear(a.admin(), Instant.parse("9999-01-01T00:00:00Z"), "")).hasStatus(HttpStatus.BAD_REQUEST);
        servicios.desactivar(a.id(), a.servicio());
        assertRegla(crear(a.admin(), lunes(10, 0), ""), "SERVICIO_INACTIVO");
    }

    // --- Cliente eliminado ---

    @Test
    void noSeEliminaUnClienteConReservasAgendadasYSuHistorialSeConserva() {
        MvcTestResult reserva = crear(a.empleado(), lunes(10, 0), "");
        String cliente = "/api/clientes/" + a.cliente();

        assertRegla(enviar(a.admin(), POST, cliente + "/eliminar", null), "CLIENTE_CON_RESERVAS");
        enviar(a.admin(), POST, ruta(reserva) + "/cancelar", null);
        assertThat(enviar(a.admin(), POST, cliente + "/eliminar", null)).hasStatus(HttpStatus.NO_CONTENT);

        // Ya no se le puede agendar, pero su reserva anterior sigue mostrando quién era.
        assertThat(crear(a.admin(), lunes(11, 0), "")).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(enviar(a.empleado(), GET, ruta(reserva), null))
                .hasStatusOk().bodyJson().extractingPath("$.clienteNombre").isEqualTo("Carla");

        assertThat(enviar(a.admin(), POST, cliente + "/restaurar", null)).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(crear(a.empleado(), lunes(11, 0), "")).hasStatus(HttpStatus.CREATED);
    }

    @Test
    void eliminarYAgendarALaVezNuncaDejaUnaReservaDeUnClienteEliminado() throws Exception {
        try (var hilos = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 10; i++) {
                Negocio n = crearNegocio();
                Callable<Integer> eliminar = () ->
                        enviar(n.admin(), POST, "/api/clientes/" + n.cliente() + "/eliminar", null).getResponse().getStatus();
                Callable<Integer> agendar = () -> enviar(n.empleado(), POST, "/api/reservas",
                        json(n, n.empleadoId(), lunes(10, 0), "")).getResponse().getStatus();
                List<Integer> estados = new ArrayList<>();
                for (var resultado : hilos.invokeAll(List.of(eliminar, agendar))) {
                    estados.add(resultado.get());
                }
                // Gana una de las dos, nunca ambas.
                assertThat(estados).isIn(List.of(204, 404), List.of(422, 201));
            }
        }
    }

    // --- Agenda ---

    @Test
    void laAgendaFiltraPorDiaYProfesional() {
        UUID delEmpleado = id(crear(a.empleado(), lunes(10, 0), ""));
        UUID delAdmin = id(enviar(a.empleado(), POST, "/api/reservas", json(a, a.adminId(), lunes(10, 0), "")));

        String dia = "/api/reservas?desde=" + LUNES + "&hasta=" + LUNES;
        assertThat(ids(enviar(a.empleado(), GET, dia, null))).containsExactlyInAnyOrder(delEmpleado, delAdmin);
        assertThat(ids(enviar(a.empleado(), GET, dia + "&profesionalId=" + a.adminId(), null))).containsExactly(delAdmin);
        LocalDate martes = LUNES.plusDays(1);
        assertThat(ids(enviar(a.empleado(), GET, "/api/reservas?desde=" + martes + "&hasta=" + martes, null))).isEmpty();
        assertRegla(enviar(a.empleado(), GET, "/api/reservas?desde=" + LUNES + "&hasta=" + LUNES.plusDays(31), null), "RANGO_INVALIDO");
    }

    // --- Bitácora ---

    @Test
    void laBitacoraMuestraAlResponsableDeCadaAccion() {
        MvcTestResult creada = crear(a.empleado(), lunes(10, 0), "");
        modificar(a.admin(), creada, lunes(16, 0), "");
        enviar(a.empleado(), POST, ruta(creada) + "/cancelar", null);

        MvcTestResult bitacora = bitacora(a.admin(), id(creada));

        assertThat(bitacora).hasStatusOk();
        assertThat(this.<List<String>>leer(bitacora, "$[*].accion")).containsExactly("CREAR", "MODIFICAR", "CANCELAR");
        assertThat(this.<List<String>>leer(bitacora, "$[*].usuarioId")).containsExactly(
                a.empleadoId().toString(), a.adminId().toString(), a.empleadoId().toString());
        assertThat(this.<List<String>>leer(bitacora, "$[*].inicio")).containsExactly(
                lunes(10, 0).toString(), lunes(16, 0).toString(), lunes(16, 0).toString());
        assertThat(bitacora(a.empleado(), id(creada))).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void nadiePuedeModificarNiBorrarLaBitacora() {
        crear(a.empleado(), lunes(10, 0), "");

        for (String sql : List.of("UPDATE reserva_bitacora SET usuario_id = usuario_id",
                "DELETE FROM reserva_bitacora", "TRUNCATE reserva_bitacora")) {
            assertThatThrownBy(() -> jdbc.execute(sql)).as(sql).isInstanceOf(DataAccessException.class)
                    .hasStackTraceContaining("no se puede modificar ni borrar");
        }
    }

    // --- Aislamiento ---

    @Test
    void noSeAlcanzanLasReservasDeOtroNegocio() {
        Negocio b = crearNegocio();
        MvcTestResult ajena = enviar(b.admin(), POST, "/api/reservas", json(b, b.empleadoId(), lunes(10, 0), ""));
        assertThat(ajena).hasStatus(HttpStatus.CREATED);

        assertThat(enviar(a.admin(), GET, ruta(ajena), null)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(bitacora(a.admin(), id(ajena))).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(modificar(a.admin(), ajena, lunes(11, 0), "")).hasStatus(HttpStatus.NOT_FOUND);
        for (String accion : List.of("/cancelar", "/completar", "/no-asistio")) {
            assertThat(enviar(a.admin(), POST, ruta(ajena) + accion, null)).as(accion).hasStatus(HttpStatus.NOT_FOUND);
        }
        assertThat(ids(enviar(a.admin(), GET, "/api/reservas?desde=" + LUNES + "&hasta=" + LUNES, null))).isEmpty();
        assertThat(enviar(b.admin(), GET, ruta(ajena), null)).bodyJson().extractingPath("$.estado").isEqualTo("AGENDADA");
    }

    @Test
    void noSeUsanClientesServiciosNiProfesionalesDeOtroNegocio() {
        Negocio b = crearNegocio();

        for (Negocio mezcla : List.of(
                new Negocio(a.id(), null, null, a.empleadoId(), null, b.cliente(), a.servicio()),
                new Negocio(a.id(), null, null, a.empleadoId(), null, a.cliente(), b.servicio()),
                new Negocio(a.id(), null, null, b.empleadoId(), null, a.cliente(), a.servicio()))) {
            assertThat(enviar(a.admin(), POST, "/api/reservas", json(mezcla, mezcla.empleadoId(), lunes(10, 0), "")))
                    .hasStatus(HttpStatus.NOT_FOUND);
        }
    }

    // --- Apoyo ---

    private Negocio crearNegocio() {
        Usuario admin = registro.registrar(new RegistroDatos("Negocio", "Admin", correo(), "Clave-de-prueba"));
        UUID id = admin.getNegocioId();
        Usuario empleado = usuarios.save(new Usuario(id, "Empleado", correo(), "sin-clave", Rol.EMPLEADO));
        return new Negocio(id, admin.getId(), tokens.emitir(admin).token(),
                empleado.getId(), tokens.emitir(empleado).token(),
                clientes.crear(id, new ClienteDatos("Carla", null, null, null, null)).getId(),
                servicios.crear(id, new ServicioDatos("Corte", 60, 10_000)).getId());
    }

    private static Instant lunes(int hora, int minuto) {
        return LUNES.atTime(hora, minuto).atZone(SANTIAGO).toInstant();
    }

    private static String json(Negocio n, UUID profesional, Instant inicio, String extra) {
        return """
                {"clienteId":"%s","servicioId":"%s","profesionalId":"%s","inicio":"%s"%s}
                """.formatted(n.cliente(), n.servicio(), profesional, inicio, extra);
    }

    private MvcTestResult crear(String token, Instant inicio, String extra) {
        return enviar(token, POST, "/api/reservas", json(a, a.empleadoId(), inicio, extra));
    }

    private MvcTestResult modificar(String token, MvcTestResult reserva, Instant inicio, String extra) {
        int version = leer(reserva, "$.version");
        return enviar(token, PUT, ruta(reserva), json(a, a.empleadoId(), inicio, ",\"version\":" + version + extra));
    }

    private MvcTestResult bitacora(String token, UUID id) {
        return enviar(token, GET, "/api/reservas/" + id + "/bitacora", null);
    }

    private void assertRegla(MvcTestResult respuesta, String codigo) {
        assertThat(respuesta).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.codigo").isEqualTo(codigo);
    }

    private UUID id(MvcTestResult reserva) {
        return UUID.fromString(leer(reserva, "$.id"));
    }

    private String ruta(MvcTestResult reserva) {
        return "/api/reservas/" + id(reserva);
    }

    private List<UUID> ids(MvcTestResult lista) {
        assertThat(lista).hasStatusOk();
        return this.<List<String>>leer(lista, "$[*].id").stream().map(UUID::fromString).toList();
    }

    private <T> T leer(MvcTestResult respuesta, String ruta) {
        return JsonPath.read(new String(respuesta.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8), ruta);
    }

    private MvcTestResult enviar(String token, HttpMethod metodo, String ruta, String json) {
        var solicitud = api.method(metodo).uri(ruta).header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        if (json != null) {
            solicitud = solicitud.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return solicitud.exchange();
    }

    private static String correo() {
        return UUID.randomUUID() + "@example.com";
    }
}
