package cl.agendapyme;

import org.springframework.boot.SpringApplication;

public class TestAgendaPymeApplication {

	public static void main(String[] args) {
		SpringApplication.from(AgendaPymeApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
