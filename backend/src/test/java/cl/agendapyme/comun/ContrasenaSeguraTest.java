package cl.agendapyme.comun;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ContrasenaSeguraTest {

    private final ContrasenaSegura.Validador validador = new ContrasenaSegura.Validador();

    @ParameterizedTest
    @ValueSource(strings = {"Agenda-Pyme-", "Mi perro come pan!", "Ñandú_veloz_1"})
    void aceptaContrasenasSeguras(String contrasena) {
        assertThat(validador.isValid(contrasena, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Corta-Clave",         // 11 caracteres
            "sin-mayusculas-1",
            "SIN-MINUSCULAS-1",
            "SinSimbolos123",
            "Solo Espacios 123"})  // el espacio no cuenta como símbolo
    void rechazaContrasenasDebiles(String contrasena) {
        assertThat(validador.isValid(contrasena, null)).isFalse();
    }

    @Test
    void elMaximoSeMideEnBytes() {
        assertThat(validador.isValid("A-" + "a".repeat(70), null)).isTrue();
        assertThat(validador.isValid("A-" + "a".repeat(71), null)).isFalse();
        // 42 caracteres, pero cada ñ ocupa 2 bytes.
        assertThat(validador.isValid("A-" + "ñ".repeat(40), null)).isFalse();
    }
}
