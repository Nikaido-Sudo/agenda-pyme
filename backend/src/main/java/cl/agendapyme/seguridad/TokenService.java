package cl.agendapyme.seguridad;

import cl.agendapyme.usuario.Rol;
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

/** Emite los JWT y lee sus datos. El contenido es legible por cualquiera: no lleva datos personales. */
@Service
public class TokenService {

    static final String EMISOR = "agenda-pyme";
    static final String NEGOCIO = "negocio_id";
    static final String ROL = "rol";

    private final JwtEncoder encoder;
    private final JwtPropiedades propiedades;

    public TokenService(JwtEncoder encoder, JwtPropiedades propiedades) {
        this.encoder = encoder;
        this.propiedades = propiedades;
    }

    public Sesion emitir(Usuario usuario) {
        Instant ahora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiraEn = ahora.plus(propiedades.duracion());
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(usuario.getId().toString())
                .issuedAt(ahora)
                .expiresAt(expiraEn)
                .claim(NEGOCIO, usuario.getNegocioId().toString())
                .claim(ROL, usuario.getRol().name())
                .build();
        JwsHeader encabezado = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(encabezado, datos)).getTokenValue();
        return new Sesion(token, expiraEn, usuario.getNombre(), usuario.getRol());
    }

    static UsuarioActual leer(Jwt jwt) {
        return new UsuarioActual(
                UUID.fromString(jwt.getSubject()),
                UUID.fromString(jwt.getClaimAsString(NEGOCIO)),
                Rol.valueOf(jwt.getClaimAsString(ROL)));
    }
}
