package cl.agendapyme.horario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Objects;

/** Horario de la semana completa. Un día sin tramos está cerrado. */
public record HorarioDatos(@NotNull @Size(max = 50) List<@NotNull @Valid TramoDatos> tramos) {

    @AssertTrue(message = "La apertura debe ser anterior al cierre")
    public boolean isTramosOrdenados() {
        return completos().stream().allMatch(TramoDatos::ordenado);
    }

    @AssertTrue(message = "Hay tramos que se cruzan en un mismo día")
    public boolean isTramosSinCruces() {
        List<TramoDatos> lista = completos();
        for (int i = 0; i < lista.size(); i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (lista.get(i).seCruzaCon(lista.get(j))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Los incompletos ya los informa la validación de cada tramo. */
    private List<TramoDatos> completos() {
        if (tramos == null || tramos.size() > 50) {
            return List.of();
        }
        return tramos.stream().filter(Objects::nonNull).filter(TramoDatos::completo).toList();
    }
}
