package cl.agendapyme.negocio;

import cl.agendapyme.comun.RecursoDuplicadoException;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class RegistroService {

    private final NegocioRepository negocios;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;

    public RegistroService(NegocioRepository negocios, UsuarioRepository usuarios, PasswordEncoder passwordEncoder) {
        this.negocios = negocios;
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
    }

    /** Crea el negocio y su ADMIN en una sola transacción: se guardan ambos o ninguno. */
    @Transactional
    public Usuario registrar(@NotNull @Valid RegistroDatos datos) {
        if (usuarios.buscarPorEmail(datos.email()).isPresent()) {
            throw new RecursoDuplicadoException("No se puede registrar una cuenta con ese correo");
        }
        Negocio negocio = negocios.save(new Negocio(datos.nombreNegocio()));
        return usuarios.save(new Usuario(
                negocio.getId(), datos.nombreUsuario(), datos.email(),
                passwordEncoder.encode(datos.contrasena()), Rol.ADMIN));
    }
}
