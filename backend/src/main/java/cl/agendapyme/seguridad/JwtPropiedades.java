package cl.agendapyme.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.util.Base64;

/** Clave (en Base64) y duración de los JWT. */
@ConfigurationProperties("agenda.jwt")
public record JwtPropiedades(String secreto, Duration duracion) {

    private static final int MINIMO_BYTES = 32;

    SecretKey clave() {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secreto.strip());
        } catch (IllegalArgumentException e) {
            // Sin la causa, para no mostrar parte de la clave.
            throw new IllegalStateException("JWT_SECRET no está en Base64");
        }
        if (bytes.length < MINIMO_BYTES) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 256 bits: openssl rand -base64 48");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Override
    public String toString() {
        return "JwtPropiedades[duracion=" + duracion + "]";
    }
}
