package cl.agendapyme;

import cl.agendapyme.seguridad.TokenService;
import cl.agendapyme.usuario.EmpleadoDatos;
import cl.agendapyme.usuario.EmpleadoService;
import cl.agendapyme.usuario.Usuario;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/** Gestión de empleados, contraseña inicial y vigencia de las sesiones. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class EmpleadosApiTest {

    private static final String INICIAL = "Clave-inicial-1";
    private static final String PROPIA = "Clave-propia-22";

    @Autowired
    private WebApplicationContext contexto;
    @Autowired
    private NegociosDePrueba negocios;
    @Autowired
    private EmpleadoService empleados;
    @Autowired
    private TokenService tokens;
    @Autowired
    private JdbcTemplate jdbc;

    private MockMvcTester api;
    private Usuario admin;
    private String tokenAdmin;

    @BeforeEach
    void preparar() {
        api = MockMvcTester.from(contexto, constructor -> constructor.apply(springSecurity()).build());
        admin = negocios.crear("Negocio");
        tokenAdmin = tokens.emitir(admin).token();
    }

    @Test
    void elEmpleadoDebeCambiarLaContrasenaInicialAntesDeTrabajar() {
        assertThat(crearPorApi(tokenAdmin, "")).hasStatus(HttpStatus.CREATED);
        MvcTestResult login = iniciarSesion(INICIAL);
        assertThat(login).hasStatusOk().bodyJson().extractingPath("$.debeCambiarContrasena").isEqualTo(true);
        String inicial = token(login);
        assertThat(consultar(inicial, "/api/clientes")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(consultar(inicial, "/api/servicios")).hasStatus(HttpStatus.FORBIDDEN);

        MvcTestResult cambio = cambiarContrasena(inicial, INICIAL, PROPIA);

        assertThat(cambio).hasStatusOk().bodyJson().extractingPath("$.debeCambiarContrasena").isEqualTo(false);
        assertThat(consultar(token(cambio), "/api/clientes")).hasStatusOk();
        // Quien conocía la contraseña inicial pierde la sesión y no puede volver a entrar.
        assertThat(consultar(inicial, "/api/clientes")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(iniciarSesion(INICIAL)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(iniciarSesion(PROPIA)).hasStatusOk();
    }

    @Test
    void elCambioExigeLaClaveActualYUnaNuevaSeguraYDistinta() {
        crear(admin);
        String token = token(iniciarSesion(INICIAL));

        assertThat(cambiarContrasena(token, INICIAL, INICIAL)).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(cambiarContrasena(token, INICIAL, "debil")).hasStatus(HttpStatus.BAD_REQUEST);
        for (int i = 0; i < 3; i++) {
            assertThat(cambiarContrasena(token, "Clave-equivocada", PROPIA)).hasStatus(HttpStatus.UNAUTHORIZED);
        }
        // Tres fallos bloquean la cuenta también aquí.
        assertThat(cambiarContrasena(token, INICIAL, PROPIA)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(api.post().uri("/api/auth/cambiar-contrasena").contentType(MediaType.APPLICATION_JSON)
                .content("{}")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void desactivarCortaElAccesoDeInmediatoYReactivarNoReviveLaSesion() {
        UUID id = crear(admin).getId();
        String token = token(cambiarContrasena(token(iniciarSesion(INICIAL)), INICIAL, PROPIA));
        assertThat(consultar(token, "/api/clientes")).hasStatusOk();

        assertThat(publicar(tokenAdmin, "/api/empleados/" + id + "/desactivar", null)).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(consultar(token, "/api/clientes")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(iniciarSesion(PROPIA)).hasStatus(HttpStatus.UNAUTHORIZED);

        assertThat(publicar(tokenAdmin, "/api/empleados/" + id + "/activar", null)).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(consultar(token, "/api/clientes")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(iniciarSesion(PROPIA)).hasStatusOk();
    }

    @Test
    void desactivarElNegocioCortaElAccesoDeInmediato() {
        assertThat(consultar(tokenAdmin, "/api/clientes")).hasStatusOk();
        jdbc.update("UPDATE negocio SET activo = FALSE WHERE id = ?", admin.getNegocioId());

        assertThat(consultar(tokenAdmin, "/api/clientes")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void unEmpleadoNoPuedeAdministrarEmpleados() {
        UUID id = crear(admin).getId();
        String token = token(cambiarContrasena(token(iniciarSesion(INICIAL)), INICIAL, PROPIA));

        assertThat(consultar(token, "/api/empleados")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(crearPorApi(token, "")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(publicar(token, "/api/empleados/" + id + "/desactivar", null)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(publicar(token, "/api/empleados/" + id + "/activar", null)).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void noSeAlcanzanLosEmpleadosDeOtroNegocio() {
        Usuario otroAdmin = negocios.crear("Otro");
        UUID ajeno = crear(otroAdmin).getId();

        assertThat(consultar(tokenAdmin, "/api/empleados")).hasStatusOk().bodyJson().isEqualTo("[]");
        assertThat(publicar(tokenAdmin, "/api/empleados/" + ajeno + "/desactivar", null)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(publicar(tokenAdmin, "/api/empleados/" + ajeno + "/activar", null)).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(empleados.listar(otroAdmin.getNegocioId())).extracting(Usuario::isActivo).containsExactly(true);
    }

    @Test
    void unEmpleadoVeSoloLosProfesionalesActivosDeSuNegocioYSinSusCorreos() {
        UUID id = crear(admin).getId();
        String token = token(cambiarContrasena(token(iniciarSesion(INICIAL)), INICIAL, PROPIA));
        negocios.crear("Otro");

        // Coincidencia exacta: ni gente de otro negocio ni datos de más.
        assertThat(consultar(token, "/api/profesionales")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                [{"id":"%s","nombre":"Admin","propio":false},{"id":"%s","nombre":"Luis","propio":true}]
                """.formatted(admin.getId(), id));

        empleados.desactivar(admin.getNegocioId(), id);
        assertThat(consultar(tokenAdmin, "/api/profesionales")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                [{"id":"%s","nombre":"Admin","propio":true}]
                """.formatted(admin.getId()));
        assertThat(api.get().uri("/api/profesionales")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void soloExisteUnAdminPorNegocio() {
        // Pedir el rol en la solicitud no tiene efecto.
        crearPorApi(tokenAdmin, ",\"rol\":\"ADMIN\"");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM usuario WHERE negocio_id = ? AND rol = 'ADMIN'",
                Integer.class, admin.getNegocioId())).isEqualTo(1);

        // Tampoco es posible escribiendo directo en la base.
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO usuario (negocio_id, nombre, nombre_usuario, password_hash, rol) VALUES (?, 'Otro', 'otro', 'x', 'ADMIN')
                """, admin.getNegocioId())).isInstanceOf(DuplicateKeyException.class);

        // El ADMIN no es un empleado: no puede desactivarse y dejar el negocio sin acceso.
        assertThat(publicar(tokenAdmin, "/api/empleados/" + admin.getId() + "/desactivar", null))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void validaLosDatosYNoDevuelveLaContrasena() {
        MvcTestResult creado = crearPorApi(tokenAdmin, "");

        assertThat(creado).hasStatus(HttpStatus.CREATED);
        assertThat(creado).bodyText().doesNotContain(INICIAL, "$2", "assword");
        assertThat(crearPorApi(tokenAdmin, "")).hasStatus(HttpStatus.CONFLICT);
        assertThat(publicar(tokenAdmin, "/api/empleados", """
                {"nombre":"Luis","usuario":"otro","contrasenaInicial":"debil"}
                """)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void elCorreoEsOpcionalYElUsuarioSoloSeRepiteEntreEmpresas() {
        assertThat(crearPorApi(tokenAdmin, ",\"email\":\"\"")).hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.email").isNull();
        assertThat(crearPorApi(tokens.emitir(negocios.crear("Otro")).token(), ",\"email\":\"luis@example.com\""))
                .hasStatus(HttpStatus.CREATED).bodyJson().extractingPath("$.email").isEqualTo("luis@example.com");

        assertThat(crearPorApi(tokenAdmin, "")).hasStatus(HttpStatus.CONFLICT);
        assertThat(publicar(tokenAdmin, "/api/empleados", """
                {"nombre":"Luis","usuario":"luis vera","email":"no-es-correo","contrasenaInicial":"%s"}
                """.formatted(INICIAL))).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errores").asMap().containsOnlyKeys("usuario", "email");
    }

    private Usuario crear(Usuario administrador) {
        return empleados.crear(administrador.getNegocioId(), new EmpleadoDatos("Luis", "luis", null, INICIAL));
    }

    private MvcTestResult crearPorApi(String token, String extra) {
        return publicar(token, "/api/empleados", """
                {"nombre":"Luis","usuario":"luis","contrasenaInicial":"%s"%s}
                """.formatted(INICIAL, extra));
    }

    private MvcTestResult iniciarSesion(String contrasena) {
        return api.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"empresa":"%s","usuario":"luis","contrasena":"%s"}
                """.formatted(negocios.codigo(admin), contrasena)).exchange();
    }

    private MvcTestResult cambiarContrasena(String token, String actual, String nueva) {
        return publicar(token, "/api/auth/cambiar-contrasena", """
                {"actual":"%s","nueva":"%s"}
                """.formatted(actual, nueva));
    }

    private MvcTestResult publicar(String token, String ruta, String json) {
        var solicitud = api.post().uri(ruta).header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        if (json != null) {
            solicitud = solicitud.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return solicitud.exchange();
    }

    private MvcTestResult consultar(String token, String ruta) {
        return api.get().uri(ruta).header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
    }

    private static String token(MvcTestResult respuesta) {
        assertThat(respuesta).hasStatusOk();
        return JsonPath.read(new String(respuesta.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8), "$.token");
    }
}
