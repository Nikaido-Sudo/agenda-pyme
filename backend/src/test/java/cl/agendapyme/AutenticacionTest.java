package cl.agendapyme;

import cl.agendapyme.negocio.RegistroDatos;
import cl.agendapyme.negocio.RegistroService;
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
import java.util.UUID;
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
    private RegistroService registro;

    @Autowired
    private JdbcTemplate jdbc;

    private String email;
    private Usuario admin;

    @BeforeEach
    void registrarNegocio() {
        email = UUID.randomUUID() + "@example.com";
        admin = registro.registrar(new RegistroDatos("Negocio", "Ana", email, CORRECTA));
    }

    @Test
    void conCredencialesCorrectasDevuelveElUsuarioYSuNegocio() {
        Usuario usuario = autenticacion.autenticar(new LoginDatos(" " + email.toUpperCase(), CORRECTA));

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
        assertRechazado(email, CORRECTA);
    }

    @Test
    void alTerminarElBloqueoSePuedeEntrarYSeRecuperanLosIntentos() {
        fallar();
        fallar();
        fallar();
        jdbc.update("UPDATE usuario SET bloqueado_hasta = now() - interval '1 second' WHERE id = ?", admin.getId());

        fallar();
        fallar();
        assertThat(autenticacion.autenticar(new LoginDatos(email, CORRECTA))).isNotNull();
        assertThat(bloqueadoHasta()).isNull();
    }

    @Test
    void unInicioExitosoReiniciaElContador() {
        fallar();
        fallar();
        autenticacion.autenticar(new LoginDatos(email, CORRECTA));
        fallar();
        fallar();

        assertThat(autenticacion.autenticar(new LoginDatos(email, CORRECTA))).isNotNull();
    }

    @Test
    void losIntentosSimultaneosSeCuentanTodos() throws Exception {
        Callable<Throwable> intento = () -> catchThrowable(
                () -> autenticacion.autenticar(new LoginDatos(email, INCORRECTA)));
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

        assertRechazado(email, CORRECTA);
    }

    @Test
    void elUsuarioDeUnNegocioInactivoNoPuedeEntrar() {
        jdbc.update("UPDATE negocio SET activo = FALSE WHERE id = ?", admin.getNegocioId());

        assertRechazado(email, CORRECTA);
    }

    @Test
    void elErrorNoRevelaSiElCorreoExiste() {
        Throwable inexistente = catchThrowable(() -> autenticacion.autenticar(
                new LoginDatos(UUID.randomUUID() + "@example.com", CORRECTA)));
        Throwable claveMala = catchThrowable(() -> autenticacion.autenticar(new LoginDatos(email, INCORRECTA)));

        assertThat(inexistente).isInstanceOf(CredencialesInvalidasException.class).hasMessage(claveMala.getMessage());
    }

    private void fallar() {
        assertRechazado(email, INCORRECTA);
    }

    private void assertRechazado(String correo, String contrasena) {
        assertThat(catchThrowable(() -> autenticacion.autenticar(new LoginDatos(correo, contrasena))))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    private Instant bloqueadoHasta() {
        OffsetDateTime valor = jdbc.queryForObject(
                "SELECT bloqueado_hasta FROM usuario WHERE id = ?", OffsetDateTime.class, admin.getId());
        return valor == null ? null : valor.toInstant();
    }
}
