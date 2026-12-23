package cl.agendapyme.seguridad;

import cl.agendapyme.negocio.NegocioRepository;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * La firma demuestra que el token es nuestro; aquí se comprueba que siga vigente:
 * usuario y negocio activos, y misma versión de sesión.
 */
@Component
public class VerificadorSesion {

    private final UsuarioRepository usuarios;
    private final NegocioRepository negocios;

    public VerificadorSesion(UsuarioRepository usuarios, NegocioRepository negocios) {
        this.usuarios = usuarios;
        this.negocios = negocios;
    }

    @Transactional(readOnly = true)
    public AbstractAuthenticationToken autenticar(Jwt jwt) {
        Usuario usuario = usuarios.findByIdAndNegocioId(TokenService.usuarioId(jwt), TokenService.negocioId(jwt))
                .filter(Usuario::isActivo)
                .filter(u -> TokenService.esVersion(jwt, u.getVersionSesion()))
                .filter(u -> negocios.existsByIdAndActivoTrue(u.getNegocioId()))
                .orElseThrow(() -> new InvalidBearerTokenException("Sesión no vigente"));
        // Con el cambio de contraseña pendiente no recibe rol: solo puede cambiarla.
        List<GrantedAuthority> permisos = usuario.isDebeCambiarContrasena()
                ? List.of()
                : List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()));
        return UsernamePasswordAuthenticationToken.authenticated(
                new UsuarioActual(usuario.getId(), usuario.getNegocioId(), usuario.getRol()), null, permisos);
    }
}
