package cl.agendapyme.seguridad;

import cl.agendapyme.negocio.NegocioRepository;
import cl.agendapyme.usuario.Usuario;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Emite los JWT y lee sus datos. El contenido es legible por cualquiera: no lleva datos personales.
 * El rol no va en el token: VerificadorSesion lo toma de la base de datos.
 */
@Service
public class TokenService {

    static final String EMISOR = "agenda-pyme";
    static final String NEGOCIO = "negocio_id";
    static final String VERSION = "version";

    private final JwtEncoder encoder;
    private final JwtPropiedades propiedades;
    private final NegocioRepository negocios;

    public TokenService(JwtEncoder encoder, JwtPropiedades propiedades, NegocioRepository negocios) {
        this.encoder = encoder;
        this.propiedades = propiedades;
        this.negocios = negocios;
    }

    /** Crea y firma el token del usuario, y lo entrega junto con los datos que muestra la pantalla. */
    public Sesion emitir(Usuario usuario) {
        Instant ahora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiraEn = ahora.plus(propiedades.duracion());
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(usuario.getId().toString())
                .issuedAt(ahora)
                .expiresAt(expiraEn)
                .claim(NEGOCIO, usuario.getNegocioId().toString())
                .claim(VERSION, usuario.getVersionSesion())
                .build();
        JwsHeader encabezado = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(encabezado, datos)).getTokenValue();
        String empresa = negocios.buscarCodigo(usuario.getNegocioId()).orElseThrow();
        String negocio = negocios.buscarNombre(usuario.getNegocioId()).orElseThrow();
        return new Sesion(token, expiraEn, empresa, negocio, usuario.getNombre(), usuario.getRol(),
                usuario.isDebeCambiarContrasena());
    }

    static UUID usuarioId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    static UUID negocioId(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString(NEGOCIO));
    }

    /** Indica si el token es de la versión de sesión vigente. Al subir la versión del usuario, sus tokens anteriores dejan de servir. */
    static boolean esVersion(Jwt jwt, int version) {
        return jwt.getClaim(VERSION) instanceof Number numero && numero.longValue() == version;
    }
}
