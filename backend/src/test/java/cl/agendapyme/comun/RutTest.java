package cl.agendapyme.comun;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class RutTest {

    @ParameterizedTest
    @ValueSource(strings = {"12.345.678-5", "12345678-5", "123456785", " 12 345 678 - 5 "})
    void dejaTodosLosFormatosIguales(String texto) {
        assertThat(Rut.normalizar(texto)).isEqualTo("12345678-5");
    }

    @Test
    void unTextoVacioEsAusenciaDeRut() {
        assertThat(Rut.normalizar(null)).isNull();
        assertThat(Rut.normalizar("  ")).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"12.345.678-5", "11111111-1", "1000005-K", "1000005-k", "1000013-0"})
    void aceptaRutsValidos(String texto) {
        assertThat(Rut.esValido(texto)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678-9", "1000005-0", "1000013-K", "5", "-", "abc", "0-0", "123456789012-3", "1234A678-5"})
    void rechazaRutsInvalidos(String texto) {
        assertThat(Rut.esValido(texto)).isFalse();
    }
}
