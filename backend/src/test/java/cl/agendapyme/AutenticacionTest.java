package cl.agendapyme;

import cl.agendapyme.seguridad.AutenticacionService;
import cl.agendapyme.seguridad.CredencialesInvalidasException;
import cl.agendapyme.seguridad.LoginDatos;
import cl.agendapyme.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.within;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AutenticacionTest {

    private static final String CORRECTA = "Clave-de-prueba";
    private static final String INCORRECTA = "Otra-clave-mala";

    @Autowired
    private AutenticacionService autenticacion;

    @Autowired
    private NegociosDePrueba negocios;

    @Autowired
    private JdbcTemplate jdbc;

    private String empresa;
    private Usuario admin;

    @BeforeEach
    void registrarNegocio() {
        admin = negocios.crear("Negocio");
        empresa = negocios.codigo(admin);
    }

    @Test
    void conCredencialesCorrectasDevuelveElUsuarioYSuNegocio() {
        Usuario usuario = autenticacion.autenticar(new LoginDatos(" " + empresa.toUpperCase(), "Admin ", CORRECTA));

        assertThat(usuario.getId()).isEqualTo(admin.getId());
        assertThat(usuario.getNegocioId()).isEqualTo(admin.getNegocioId());
    }

    @Test
    void elTercerFalloBloqueaPor30MinutosInclusoConLaClaveCorrecta() {
        fallar();
        fallar();
        assertThat(bloqueadoHasta()).isNull();
        fallar();

        assertThat(bloqueadoHasta()).isCloseTo(Instant.now().plus(Duration.ofMinutes(30)), within(Duration.ofMinutes(1)));
        assertRechazado(CORRECTA);
    }

    @Test
    void alTerminarElBloqueoSePuedeEntrarYSeRecuperanLosIntentos() {
        fallar();
        fallar();
        fallar();
        jdbc.update("UPDATE usuario SET bloqueado_hasta = now() - interval '1 second' WHERE id = ?", admin.getId());

        fallar();
        fallar();
        assertThat(autenticacion.autenticar(new LoginDatos(empresa, "admin", CORRECTA))).isNotNull();
        assertThat(bloqueadoHasta()).isNull();
    }

    @Test
    void unInicioExitosoReiniciaElContador() {
        fallar();
        fallar();
        autenticacion.autenticar(new LoginDatos(empresa, "admin", CORRECTA));
        fallar();
        fallar();

        assertThat(autenticacion.autenticar(new LoginDatos(empresa, "admin", CORRECTA))).isNotNull();
    }

    @Test
    void losIntentosSimultaneosSeCuentanTodos() throws Exception {
        Callable<Throwable> intento = () -> catchThrowable(
                () -> autenticacion.autenticar(new LoginDatos(empresa, "admin", INCORRECTA)));
        try (var hilos = Executors.newFixedThreadPool(3)) {
            for (var resultado : hilos.invokeAll(Collections.nCopies(3, intento))) {
                assertThat(resultado.get()).isInstanceOf(CredencialesInvalidasException.class);
            }
        }

        assertThat(bloqueadoHasta()).isNotNull();
    }

    @Test
    void unUsuarioInactivoNoPuedeEntrar() {
        jdbc.update("UPDATE usuario SET activo = FALSE WHERE id = ?", admin.getId());

        assertRechazado(CORRECTA);
    }

    @Test
    void elUsuarioDeUnNegocioInactivoNoPuedeEntrar() {
        jdbc.update("UPDATE negocio SET activo = FALSE WHERE id = ?", admin.getNegocioId());

        assertRechazado(CORRECTA);
    }

    @Test
    void elErrorNoRevelaSiLaEmpresaOElUsuarioExisten() {
        String claveMala = error(empresa, "admin", INCORRECTA);

        assertThat(error(empresa, "no-existe", CORRECTA)).isEqualTo(claveMala);
        assertThat(error("no-existe", "admin", CORRECTA)).isEqualTo(claveMala);
    }

    @Test
    void elMismoUsuarioEnDosEmpresasSonCuentasDistintas() {
        Usuario otro = negocios.crear("Otra");
        for (int i = 0; i < 3; i++) {
            fallar();
        }

        // Bloquear la cuenta de una empresa no afecta a la de la otra.
        assertThat(autenticacion.autenticar(new LoginDatos(negocios.codigo(otro), "admin", CORRECTA)).getId())
                .isEqualTo(otro.getId());
        assertRechazado(CORRECTA);
    }

    private String error(String codigo, String usuario, String contrasena) {
        Throwable error = catchThrowable(() -> autenticacion.autenticar(new LoginDatos(codigo, usuario, contrasena)));
        assertThat(error).isInstanceOf(CredencialesInvalidasException.class);
        return error.getMessage();
    }

    private void fallar() {
        assertRechazado(INCORRECTA);
    }

    private void assertRechazado(String contrasena) {
        assertThat(catchThrowable(() -> autenticacion.autenticar(new LoginDatos(empresa, "admin", contrasena))))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    private Instant bloqueadoHasta() {
        OffsetDateTime valor = jdbc.queryForObject(
                "SELECT bloqueado_hasta FROM usuario WHERE id = ?", OffsetDateTime.class, admin.getId());
        return valor == null ? null : valor.toInstant();
    }
}
