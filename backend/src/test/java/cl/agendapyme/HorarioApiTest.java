package cl.agendapyme;

import cl.agendapyme.horario.HorarioAtencion;
import cl.agendapyme.horario.HorarioDatos;
import cl.agendapyme.horario.HorarioService;
import cl.agendapyme.horario.TramoDatos;
import cl.agendapyme.negocio.RegistroDatos;
import cl.agendapyme.negocio.RegistroService;
import cl.agendapyme.seguridad.TokenService;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class HorarioApiTest {

    private static final String LUNES_CON_ALMUERZO = """
            {"tramos":[{"diaSemana":1,"apertura":"15:00","cierre":"19:00"},
                       {"diaSemana":1,"apertura":"09:00","cierre":"13:00"}]}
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
    private HorarioService horarios;
    @Autowired
    private JdbcTemplate jdbc;

    private MockMvcTester api;
    private UUID negocioA;
    private UUID negocioB;
    private String adminA;
    private String empleadoA;

    @BeforeEach
    void preparar() {
        api = MockMvcTester.from(contexto, constructor -> constructor.apply(springSecurity()).build());
        Usuario a = registrar("Negocio A");
        negocioA = a.getNegocioId();
        negocioB = registrar("Negocio B").getNegocioId();
        adminA = tokens.emitir(a).token();
        empleadoA = tokens.emitir(usuarios.save(
                new Usuario(negocioA, "Empleado", correo(), "sin-clave", Rol.EMPLEADO))).token();
    }

    @Test
    void elAdminDefineVariosTramosYElEmpleadoLosConsultaOrdenados() {
        assertThat(guardar(adminA, LUNES_CON_ALMUERZO)).hasStatusOk();

        assertThat(consultar(empleadoA)).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"tramos":[{"diaSemana":1,"apertura":"09:00:00","cierre":"13:00:00"},
                           {"diaSemana":1,"apertura":"15:00:00","cierre":"19:00:00"}]}
                """);
    }

    @Test
    void guardarReemplazaLaSemanaCompleta() {
        guardar(adminA, LUNES_CON_ALMUERZO);

        assertThat(guardar(adminA, tramo(6, "10:00", "14:00"))).hasStatusOk();
        assertThat(horarios.obtener(negocioA)).extracting(HorarioAtencion::getDiaSemana).containsExactly(6);

        assertThat(guardar(adminA, "{\"tramos\":[]}")).hasStatusOk();
        assertThat(horarios.obtener(negocioA)).isEmpty();
    }

    @Test
    void unHorarioInvalidoResponde400YConservaElAnterior() {
        guardar(adminA, LUNES_CON_ALMUERZO);

        for (String invalido : List.of(
                tramo(0, "09:00", "13:00"),
                tramo(8, "09:00", "13:00"),
                tramo(1, "13:00", "09:00"),
                tramo(1, "09:00", "09:00"),
                "{\"tramos\":[{\"diaSemana\":1,\"apertura\":\"09:00\"}]}",
                "{\"tramos\":[null]}",
                "{}",
                """
                {"tramos":[{"diaSemana":1,"apertura":"09:00","cierre":"13:00"},
                           {"diaSemana":1,"apertura":"12:59","cierre":"19:00"}]}
                """)) {
            assertThat(guardar(adminA, invalido)).as(invalido).hasStatus(HttpStatus.BAD_REQUEST);
        }

        assertThat(horarios.obtener(negocioA)).hasSize(2);
    }

    @Test
    void dosTramosSeguidosOEnDiasDistintosNoSeCruzan() {
        assertThat(guardar(adminA, """
                {"tramos":[{"diaSemana":1,"apertura":"09:00","cierre":"13:00"},
                           {"diaSemana":1,"apertura":"13:00","cierre":"19:00"},
                           {"diaSemana":2,"apertura":"09:00","cierre":"13:00"}]}
                """)).hasStatusOk();
    }

    @Test
    void elEmpleadoNoPuedeModificarloYSinSesionNoSeVe() {
        assertThat(guardar(empleadoA, LUNES_CON_ALMUERZO)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(api.get().uri("/api/horario")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(horarios.obtener(negocioA)).isEmpty();
    }

    @Test
    void cadaNegocioVeYModificaSoloSuHorario() {
        horarios.reemplazar(negocioB, new HorarioDatos(List.of(
                new TramoDatos(3, LocalTime.of(8, 0), LocalTime.of(12, 0)))));
        assertThat(consultar(adminA)).hasStatusOk().bodyJson().isStrictlyEqualTo("{\"tramos\":[]}");

        guardar(adminA, LUNES_CON_ALMUERZO);
        guardar(adminA, "{\"tramos\":[],\"negocioId\":\"" + negocioB + "\"}");

        assertThat(horarios.obtener(negocioB)).extracting(HorarioAtencion::getDiaSemana).containsExactly(3);
    }

    @Test
    void laBaseDeDatosImpideTramosCruzados() {
        guardar(adminA, LUNES_CON_ALMUERZO);
        String insertar = """
                INSERT INTO horario_atencion (negocio_id, dia_semana, hora_apertura, hora_cierre)
                VALUES (?, 1, '12:00', '16:00')
                """;

        assertThatThrownBy(() -> jdbc.update(insertar, negocioA)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.update(insertar, negocioB)).isEqualTo(1);
    }

    @Test
    void losCambiosSimultaneosNoDejanUnHorarioMezclado() throws Exception {
        HorarioDatos semana = new HorarioDatos(List.of(
                new TramoDatos(1, LocalTime.of(9, 0), LocalTime.of(13, 0)),
                new TramoDatos(2, LocalTime.of(9, 0), LocalTime.of(13, 0))));
        Callable<List<HorarioAtencion>> cambio = () -> horarios.reemplazar(negocioA, semana);
        try (var hilos = Executors.newFixedThreadPool(4)) {
            for (var resultado : hilos.invokeAll(Collections.nCopies(4, cambio))) {
                assertThat(resultado.get()).hasSize(2);
            }
        }

        assertThat(horarios.obtener(negocioA)).hasSize(2);
    }

    private MvcTestResult guardar(String token, String json) {
        return api.put().uri("/api/horario").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult consultar(String token) {
        return api.get().uri("/api/horario").header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
    }

    private static String tramo(int dia, String apertura, String cierre) {
        return "{\"tramos\":[{\"diaSemana\":%d,\"apertura\":\"%s\",\"cierre\":\"%s\"}]}".formatted(dia, apertura, cierre);
    }

    private Usuario registrar(String nombre) {
        return registro.registrar(new RegistroDatos(nombre, "Admin", correo(), "Clave-de-prueba"));
    }

    private static String correo() {
        return UUID.randomUUID() + "@example.com";
    }
}
