package cl.agendapyme;

import cl.agendapyme.negocio.RegistroDatos;
import cl.agendapyme.negocio.RegistroService;
import cl.agendapyme.seguridad.AutenticacionService;
import cl.agendapyme.seguridad.CredencialesInvalidasException;
import cl.agendapyme.seguridad.LoginDatos;
import cl.agendapyme.seguridad.RestablecerAdminComando;
import cl.agendapyme.seguridad.RestablecerAdminService;
import cl.agendapyme.seguridad.TokenService;
import cl.agendapyme.usuario.EmpleadoDatos;
import cl.agendapyme.usuario.EmpleadoService;
import cl.agendapyme.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.context.WebApplicationContext;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/** Restablecer contraseñas olvidadas: el ADMIN a sus empleados y el responsable técnico al ADMIN. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class RestablecerContrasenaTest {

    private static final String OLVIDADA = "Clave-olvidada-1";
    private static final String TEMPORAL = "Clave-temporal-2";

    @Autowired
    private WebApplicationContext contexto;
    @Autowired
    private RegistroService registro;
    @Autowired
    private EmpleadoService empleados;
    @Autowired
    private AutenticacionService autenticacion;
    @Autowired
    private RestablecerAdminService restablecerAdmin;
    @Autowired
    private TokenService tokens;

    private MockMvcTester api;
    private Usuario admin;
    private Usuario empleado;

    @BeforeEach
    void preparar() {
        api = MockMvcTester.from(contexto, constructor -> constructor.apply(springSecurity()).build());
        admin = registro.registrar(new RegistroDatos("Barbería Central", "Ana", correo(), OLVIDADA));
        empleado = empleados.crear(admin.getNegocioId(), new EmpleadoDatos("Luis", correo(), OLVIDADA));
    }

    @Test
    void elAdminRestableceLaClaveDeSuEmpleadoYLevantaElBloqueo() {
        String sesionAnterior = tokens.emitir(empleado).token();
        for (int i = 0; i < 3; i++) {
            assertNoEntra(empleado, "Clave-equivocada");
        }
        assertNoEntra(empleado, OLVIDADA);

        assertThat(restablecerPorApi(admin, empleado.getId(), TEMPORAL)).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(entrar(empleado, TEMPORAL).isDebeCambiarContrasena()).isTrue();
        assertNoEntra(empleado, OLVIDADA);
        assertThat(api.get().uri("/api/clientes").header(HttpHeaders.AUTHORIZATION, "Bearer " + sesionAnterior))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void soloSuPropioAdminPuedeRestablecerlaYConUnaClaveSegura() {
        Usuario otroAdmin = registro.registrar(new RegistroDatos("Otro", "Eva", correo(), OLVIDADA));

        assertThat(restablecerPorApi(otroAdmin, empleado.getId(), TEMPORAL)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(restablecerPorApi(empleado, empleado.getId(), TEMPORAL)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(restablecerPorApi(admin, empleado.getId(), "debil")).hasStatus(HttpStatus.BAD_REQUEST);
        // Por esta vía no se alcanza la cuenta de un ADMIN, ni siquiera la propia.
        assertThat(restablecerPorApi(admin, admin.getId(), TEMPORAL)).hasStatus(HttpStatus.NOT_FOUND);

        assertThat(entrar(empleado, OLVIDADA)).isNotNull();
        assertThat(entrar(admin, OLVIDADA)).isNotNull();
    }

    @Test
    void elComandoEntregaAlAdminUnaClaveTemporalQueNoLlegaAlLog(CapturedOutput log) throws Exception {
        String salida = comando(admin.getEmail() + "\nSI\n");

        assertThat(salida).contains("Barbería Central", "Ana");
        Matcher clave = Pattern.compile("Contraseña temporal: (\\S+)").matcher(salida);
        assertThat(clave.find()).isTrue();
        assertThat(entrar(admin, clave.group(1)).isDebeCambiarContrasena()).isTrue();
        assertNoEntra(admin, OLVIDADA);
        assertThat(log.getAll()).contains("Contraseña de ADMIN restablecida").doesNotContain(clave.group(1));
        assertThat(comando(admin.getEmail() + "\nSI\n")).doesNotContain(clave.group(1));
    }

    @Test
    void elComandoNoCambiaNadaSinConfirmacionNiParaQuienNoEsAdmin() throws Exception {
        assertThat(comando(admin.getEmail() + "\nno\n")).contains("Cancelado");
        assertThat(comando(admin.getEmail() + "\n")).contains("Cancelado");
        assertThat(comando(empleado.getEmail() + "\nSI\n")).contains("No hay un ADMIN");
        assertThat(comando(correo() + "\nSI\n")).contains("No hay un ADMIN");

        assertThat(entrar(admin, OLVIDADA)).isNotNull();
        assertThat(entrar(empleado, OLVIDADA)).isNotNull();
    }

    private String comando(String entrada) throws Exception {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        new RestablecerAdminComando(restablecerAdmin).ejecutar(
                new BufferedReader(new StringReader(entrada)), new PrintStream(salida, true, StandardCharsets.UTF_8));
        return salida.toString(StandardCharsets.UTF_8);
    }

    private MvcTestResult restablecerPorApi(Usuario quien, UUID id, String contrasena) {
        return api.post().uri("/api/empleados/" + id + "/restablecer-contrasena")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.emitir(quien).token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"contrasenaInicial\":\"" + contrasena + "\"}").exchange();
    }

    private Usuario entrar(Usuario usuario, String contrasena) {
        return autenticacion.autenticar(new LoginDatos(usuario.getEmail(), contrasena));
    }

    private void assertNoEntra(Usuario usuario, String contrasena) {
        assertThatThrownBy(() -> entrar(usuario, contrasena)).isInstanceOf(CredencialesInvalidasException.class);
    }

    private static String correo() {
        return UUID.randomUUID() + "@example.com";
    }
}
