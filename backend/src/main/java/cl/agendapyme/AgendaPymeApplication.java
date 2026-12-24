package cl.agendapyme;

import cl.agendapyme.negocio.NegociosComando;
import cl.agendapyme.seguridad.RestablecerAdminComando;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@SpringBootApplication
public class AgendaPymeApplication {

	public static void main(String[] args) {
		Stream.concat(NegociosComando.NOMBRES.stream(), Stream.of(RestablecerAdminComando.NOMBRE))
				.filter(List.of(args)::contains)
				.findFirst()
				.ifPresentOrElse(comando -> ejecutarComando(comando, args),
						() -> SpringApplication.run(AgendaPymeApplication.class, args));
	}

	/** Ejecuta un comando de servidor sin abrir ningún puerto web y termina. */
	private static void ejecutarComando(String nombre, String[] args) {
		SpringApplication aplicacion = new SpringApplication(AgendaPymeApplication.class);
		aplicacion.setWebApplicationType(WebApplicationType.NONE);
		aplicacion.setAdditionalProfiles(nombre);
		aplicacion.setBannerMode(Banner.Mode.OFF);
		aplicacion.setLogStartupInfo(false);
		aplicacion.setDefaultProperties(Map.of("logging.level.root", "WARN"));
		aplicacion.run(args).close();
	}

}
