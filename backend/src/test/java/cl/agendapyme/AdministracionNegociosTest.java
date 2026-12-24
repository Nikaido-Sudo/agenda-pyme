package cl.agendapyme;

import cl.agendapyme.comun.Consola;
import cl.agendapyme.comun.RecursoDuplicadoException;
import cl.agendapyme.negocio.AdministracionNegocios;
import cl.agendapyme.negocio.NegocioDatos;
import cl.agendapyme.negocio.NegociosComando;
import cl.agendapyme.seguridad.AutenticacionService;
import cl.agendapyme.seguridad.CredencialesInvalidasException;
import cl.agendapyme.seguridad.LoginDatos;
import cl.agendapyme.usuario.Usuario;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static cl.agendapyme.NegociosDePrueba.CONTRASENA;
import static cl.agendapyme.NegociosDePrueba.codigoNuevo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Alta, listado y suspensión de empresas desde el servidor. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class AdministracionNegociosTest {

    @Autowired
    private AdministracionNegocios administracion;
    @Autowired
    private NegociosDePrueba negocios;
    @Autowired
    private AutenticacionService autenticacion;
    @Autowired
    private Validator validador;
    @Autowired
    private Environment entorno;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void creaLaEmpresaYEntregaUnaClaveTemporalQueNoLlegaAlLog(CapturedOutput log) throws Exception {
        String codigo = codigoNuevo();

        String salida = comando(NegociosComando.CREAR,
                "Peluquería Ana\n " + codigo.toUpperCase() + " \nAna Rojas\nAna\n\nSI\n");

        assertThat(salida).contains("/ingresar/" + codigo);
        Matcher clave = Pattern.compile("Contraseña temporal: (\\S+)").matcher(salida);
        assertThat(clave.find()).isTrue();
        Usuario admin = autenticacion.autenticar(new LoginDatos(codigo, "ana", clave.group(1)));
        assertThat(admin.isDebeCambiarContrasena()).isTrue();
        assertThat(admin.getEmail()).isNull();
        assertThat(log.getAll()).contains("Empresa creada").doesNotContain(clave.group(1));
        assertThat(jdbc.queryForObject("SELECT password_hash FROM usuario WHERE id = ?", String.class, admin.getId()))
                .startsWith("$2");
    }

    @Test
    void repiteLaPreguntaSiElDatoEsInvalidoOElCodigoEstaOcupado() throws Exception {
        String ocupado = negocios.codigo(negocios.crear("Original"));
        String codigo = codigoNuevo();

        String salida = comando(NegociosComando.CREAR,
                "Otra\ncon espacios\n" + ocupado + "\n" + codigo + "\nEva\neva luna\neva\nno-es-correo\n\nSI\n");

        assertThat(salida).contains("Ya existe una empresa con ese código", "letras minúsculas sin tilde", "sin espacios", "Empresa creada");
        assertThat(administracion.existe(codigo)).isTrue();
    }

    @Test
    void sinConfirmarOSiSeCortaLaEntradaNoCreaNada() throws Exception {
        String codigo = codigoNuevo();

        assertThat(comando(NegociosComando.CREAR, "Otra\n" + codigo + "\nEva\neva\n\nno\n")).contains("Cancelado");
        assertThat(comando(NegociosComando.CREAR, "Otra\n" + codigo + "\n")).contains("Cancelado");

        assertThat(administracion.existe(codigo)).isFalse();
    }

    @Test
    void suspenderCortaElAccesoSoloDeEsaEmpresaYReactivarLoDevuelve() throws Exception {
        String a = negocios.codigo(negocios.crear("Empresa A"));
        String b = negocios.codigo(negocios.crear("Empresa B"));

        assertThat(comando(NegociosComando.SUSPENDER, a + "\nno\n")).contains("Empresa A", "Cancelado");
        assertThat(entra(a)).isTrue();
        assertThat(comando(NegociosComando.SUSPENDER, a + "\nSI\n")).contains("suspendida");
        assertThat(entra(a)).isFalse();
        assertThat(entra(b)).isTrue();
        assertThat(comando(NegociosComando.LISTAR, "")).containsPattern(a + " +suspendida +admin: admin")
                .containsPattern(b + " +activa");

        assertThat(comando(NegociosComando.REACTIVAR, a + "\nSI\n")).contains("reactivada");
        assertThat(entra(a)).isTrue();
        assertThat(comando(NegociosComando.SUSPENDER, "no-existe\nSI\n")).contains("No hay una empresa");
    }

    @Test
    void rechazaDatosInvalidosYCodigosRepetidosTambienEnLaBase() {
        String codigo = negocios.codigo(negocios.crear("Original"));

        assertThatThrownBy(() -> administracion.crear(new NegocioDatos("Otra", codigo, "Eva", "eva", null)))
                .isInstanceOf(RecursoDuplicadoException.class);
        assertThatThrownBy(() -> administracion.crear(new NegocioDatos(" ", "Ñandú", "Eva", "e v a", "no-es-correo")))
                .isInstanceOf(ConstraintViolationException.class);
        for (String malo : new String[]{codigo, "Con-Mayuscula", "con espacio", "-guion", ""}) {
            assertThatThrownBy(() -> jdbc.update("INSERT INTO negocio (nombre, codigo) VALUES ('X', ?)", malo))
                    .as(malo).isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    private boolean entra(String codigo) {
        try {
            return autenticacion.autenticar(new LoginDatos(codigo, "admin", CONTRASENA)) != null;
        } catch (CredencialesInvalidasException e) {
            return false;
        }
    }

    private String comando(String nombre, String entrada) throws Exception {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        new NegociosComando(administracion, validador, entorno).ejecutar(nombre, new Consola(
                new BufferedReader(new StringReader(entrada)), new PrintStream(salida, true, StandardCharsets.UTF_8)));
        return salida.toString(StandardCharsets.UTF_8);
    }
}
