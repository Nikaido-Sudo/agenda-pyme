package cl.agendapyme;

import cl.agendapyme.comun.RecursoDuplicadoException;
import cl.agendapyme.negocio.RegistroDatos;
import cl.agendapyme.negocio.RegistroService;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class RegistroTest {

    private static final String CONTRASENA = "Clave-de-prueba";

    @Autowired
    private RegistroService registro;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void creaElNegocioYSuAdminConLaContrasenaHasheada() {
        String email = emailNuevo();

        Usuario admin = registro.registrar(new RegistroDatos("Barbería", "Ana", " " + email.toUpperCase(), CONTRASENA));

        assertThat(admin.getRol()).isEqualTo(Rol.ADMIN);
        assertThat(admin.getEmail()).isEqualTo(email);
        String hash = jdbc.queryForObject(
                "SELECT password_hash FROM usuario WHERE id = ? AND negocio_id = ?",
                String.class, admin.getId(), admin.getNegocioId());
        assertThat(hash).startsWith("$2").doesNotContain(CONTRASENA);
        assertThat(passwordEncoder.matches(CONTRASENA, hash)).isTrue();
    }

    @Test
    void cadaRegistroCreaUnNegocioDistinto() {
        Usuario a = registro.registrar(new RegistroDatos("Mismo nombre", "Ana", emailNuevo(), CONTRASENA));
        Usuario b = registro.registrar(new RegistroDatos("Mismo nombre", "Bruno", emailNuevo(), CONTRASENA));

        assertThat(a.getNegocioId()).isNotEqualTo(b.getNegocioId());
    }

    @Test
    void unCorreoRepetidoNoCreaOtroNegocio() {
        String email = emailNuevo();
        String negocioRepetido = "Repetido " + UUID.randomUUID();
        registro.registrar(new RegistroDatos("Original", "Ana", email, CONTRASENA));

        assertThatThrownBy(() -> registro.registrar(
                new RegistroDatos(negocioRepetido, "Otra", email.toUpperCase(), CONTRASENA)))
                .isInstanceOf(RecursoDuplicadoException.class)
                .hasMessageNotContaining(email);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM negocio WHERE nombre = ?", Integer.class, negocioRepetido))
                .isZero();
    }

    @Test
    void rechazaDatosInvalidos() {
        assertThatThrownBy(() -> registro.registrar(new RegistroDatos("Negocio", "Ana", emailNuevo(), "debil")))
                .isInstanceOf(ConstraintViolationException.class);
        assertThatThrownBy(() -> registro.registrar(new RegistroDatos(" ", "Ana", "no-es-correo", null)))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void losDatosDeRegistroNoMuestranLaContrasena() {
        assertThat(new RegistroDatos("Negocio", "Ana", "ana@example.com", CONTRASENA).toString())
                .doesNotContain(CONTRASENA, "ana@example.com");
    }

    private static String emailNuevo() {
        return UUID.randomUUID() + "@example.com";
    }
}
