package cl.agendapyme;

import cl.agendapyme.seguridad.RestablecerAdminComando;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.List;
import java.util.Map;

@SpringBootApplication
public class AgendaPymeApplication {

	public static void main(String[] args) {
		if (List.of(args).contains(RestablecerAdminComando.NOMBRE)) {
			ejecutarComando(RestablecerAdminComando.NOMBRE, args);
			return;
		}
		SpringApplication.run(AgendaPymeApplication.class, args);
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
