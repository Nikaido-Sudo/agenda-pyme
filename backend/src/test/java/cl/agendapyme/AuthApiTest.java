package cl.agendapyme;

import cl.agendapyme.seguridad.TokenService;
import cl.agendapyme.usuario.Usuario;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

/** Registro, inicio de sesión y validación del token a través de HTTP. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AuthApiTest {

    private static final String CONTRASENA = "Clave-de-prueba";
    /** No existe: con sesión válida responde 404 y sin ella 401. */
    private static final String RUTA_PRIVADA = "/api/no-existe";

    @Autowired
    private WebApplicationContext contexto;

    @Autowired
    private NegociosDePrueba negocios;

    @Autowired
    private TokenService tokens;

    @Autowired
    private JwtEncoder encoder;

    @Autowired
    private JwtDecoder decoder;

    private MockMvcTester api;
    private Usuario admin;

    @BeforeEach
    void preparar() {
        api = MockMvcTester.from(contexto, constructor -> constructor.apply(springSecurity()).build());
        admin = negocios.crear("Barbería");
    }

    @Test
    void iniciarSesionEntregaUnTokenDeUnaHora() {
        MvcTestResult login = iniciarSesion(CONTRASENA);

        assertThat(login).hasStatusOk();
        assertThat(login).bodyJson().extractingPath("$.rol").isEqualTo("ADMIN");
        assertThat(login).bodyJson().extractingPath("$.negocio").isEqualTo("Barbería");
        assertThat(login).bodyJson().extractingPath("$.empresa").isEqualTo(negocios.codigo(admin));
        assertThat(login).bodyText().doesNotContain("$2a$", "passwordHash");
        assertThat(login).bodyJson().extractingPath("$.token").asString().satisfies(token -> {
            var jwt = decoder.decode(token);
            assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(1));
            assertThat(consultar(token)).hasStatus(HttpStatus.NOT_FOUND);
        });
    }

    @Test
    void unaClaveIncorrectaResponde401() {
        assertThat(iniciarSesion("Otra-clave-mala")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void losDatosInvalidosResponden400SinRepetirLaContrasena() {
        MvcTestResult respuesta = publicar("/api/auth/login", """
                {"empresa":" ","contrasena":"secreta-123"}
                """);

        assertThat(respuesta).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(respuesta).bodyJson().extractingPath("$.errores").asMap().containsOnlyKeys("empresa", "usuario");
        assertThat(respuesta).bodyText().doesNotContain("secreta-123");
        assertThat(publicar("/api/auth/login", "{esto no es json")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void nadiePuedeCrearUnaEmpresaDesdeLaApi() {
        String datos = """
                {"nombreNegocio":"Gratis","nombreUsuario":"Eva","email":"eva@example.com","contrasena":"%s"}
                """.formatted(CONTRASENA);

        assertThat(publicar("/api/auth/registro", datos)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(api.post().uri("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(datos)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.emitir(admin).token())).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void sinTokenSoloQuedaPublicoLoPermitido() {
        assertThat(api.get().uri(RUTA_PRIVADA)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(api.get().uri("/actuator")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(api.get().uri("/actuator/health")).hasStatusOk();
    }

    @Test
    void rechazaTokensAlteradosVencidosOFirmadosConOtraClave() {
        String valido = tokens.emitir(admin).token();
        String[] partes = valido.split("\\.");
        String otraPersona = tokens.emitir(negocios.crear("Otro")).token();
        JwtEncoder otraClave = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec("otra-clave-de-al-menos-32-bytes-de-largo".getBytes(), "HmacSHA256")));
        Instant ahora = Instant.now();

        assertThat(consultar(valido)).hasStatus(HttpStatus.NOT_FOUND);
        // Datos de otro negocio con la firma del token propio.
        assertThat(consultar(partes[0] + "." + otraPersona.split("\\.")[1] + "." + partes[2]))
                .hasStatus(HttpStatus.UNAUTHORIZED);
        // Encabezado {"alg":"none"} y sin firma.
        assertThat(consultar("eyJhbGciOiJub25lIn0." + partes[1] + ".")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(consultar(firmar(otraClave, admin, "agenda-pyme", ahora))).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(consultar(firmar(encoder, admin, "otro-emisor", ahora))).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(consultar(firmar(encoder, admin, "agenda-pyme", ahora.minus(Duration.ofHours(2)))))
                .hasStatus(HttpStatus.UNAUTHORIZED);
        // Control: el mismo método produce un token aceptado cuando todo es correcto.
        assertThat(consultar(firmar(encoder, admin, "agenda-pyme", ahora))).hasStatus(HttpStatus.NOT_FOUND);
    }

    private MvcTestResult iniciarSesion(String contrasena) {
        return publicar("/api/auth/login", """
                {"empresa":"%s","usuario":"admin","contrasena":"%s"}
                """.formatted(negocios.codigo(admin), contrasena));
    }

    private MvcTestResult publicar(String ruta, String json) {
        return api.post().uri(ruta).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult consultar(String token) {
        return api.get().uri(RUTA_PRIVADA).header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
    }

    private static String firmar(JwtEncoder firmante, Usuario usuario, String emisor, Instant emitidoEn) {
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer(emisor)
                .subject(usuario.getId().toString())
                .issuedAt(emitidoEn)
                .expiresAt(emitidoEn.plus(Duration.ofHours(1)))
                .claim("negocio_id", usuario.getNegocioId().toString())
                .claim("version", usuario.getVersionSesion())
                .build();
        return firmante.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), datos))
                .getTokenValue();
    }
}
