package cl.agendapyme;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** La V8 debe dar código y nombre de usuario válidos a las cuentas creadas cuando se ingresaba con el correo. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class MigracionV8Test {

    @Autowired
    private PostgreSQLContainer postgres;
    @Autowired
    private JdbcTemplate principal;

    @Test
    void lasCuentasExistentesConservanSuAcceso() {
        principal.execute("CREATE DATABASE migracion_v8");
        var origen = new DriverManagerDataSource(
                postgres.getJdbcUrl().replace("/" + postgres.getDatabaseName(), "/migracion_v8"),
                postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(origen).target("7").load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(origen);

        UUID ana = negocio(jdbc, "Peluquería  Ñandú & Ana");
        UUID repetida = negocio(jdbc, "peluqueria nandu ana");
        UUID rara = negocio(jdbc, "¡¿?!");
        UUID larga = negocio(jdbc, "Empresa ".repeat(15).strip());
        usuario(jdbc, ana, "José.Pérez+web@example.com", "ADMIN");
        usuario(jdbc, ana, "jose_perez.web@example.com", "EMPLEADO");
        usuario(jdbc, repetida, "jose.perez.web@example.com", "ADMIN");
        usuario(jdbc, rara, "___@example.com", "ADMIN");
        usuario(jdbc, larga, "a".repeat(64) + "@example.com", "ADMIN");

        Flyway.configure().dataSource(origen).target("8").load().migrate();

        assertThat(codigo(jdbc, ana)).isEqualTo("peluqueria-nandu-ana");
        assertThat(codigo(jdbc, repetida)).matches("peluqueria-nandu-ana-[0-9a-f]{8}");
        assertThat(codigo(jdbc, rara)).isEqualTo("empresa");
        assertThat(codigo(jdbc, larga)).startsWith("empresa-empresa").hasSizeLessThanOrEqualTo(30);
        assertThat(jdbc.queryForList("SELECT nombre_usuario FROM usuario WHERE negocio_id = ? ORDER BY length(nombre_usuario)",
                String.class, ana)).satisfiesExactly(
                        primero -> assertThat(primero).isEqualTo("jose.perez.web"),
                        segundo -> assertThat(segundo).matches("jose\\.perez\\.web\\.[0-9a-f]{8}"));
        // El mismo nombre en otra empresa no choca.
        assertThat(jdbc.queryForObject("SELECT nombre_usuario FROM usuario WHERE negocio_id = ?", String.class, repetida))
                .isEqualTo("jose.perez.web");
        assertThat(jdbc.queryForObject("SELECT nombre_usuario FROM usuario WHERE negocio_id = ?", String.class, rara))
                .isEqualTo("usuario");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM usuario WHERE email IS NOT NULL", Integer.class)).isEqualTo(5);
    }

    private static UUID negocio(JdbcTemplate jdbc, String nombre) {
        return jdbc.queryForObject("INSERT INTO negocio (nombre) VALUES (?) RETURNING id", UUID.class, nombre);
    }

    private static void usuario(JdbcTemplate jdbc, UUID negocio, String email, String rol) {
        jdbc.update("INSERT INTO usuario (negocio_id, nombre, email, password_hash, rol) VALUES (?, 'X', ?, 'x', ?)",
                negocio, email, rol);
    }

    private static String codigo(JdbcTemplate jdbc, UUID negocio) {
        return jdbc.queryForObject("SELECT codigo FROM negocio WHERE id = ?", String.class, negocio);
    }
}
