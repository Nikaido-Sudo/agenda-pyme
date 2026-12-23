package cl.agendapyme.horario;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalTime;
import java.util.UUID;

/** Un tramo de atención de un día. Las horas son locales, en la zona horaria del negocio. */
@Entity
@Table(name = "horario_atencion")
public class HorarioAtencion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "negocio_id", nullable = false, updatable = false)
    private UUID negocioId;

    /** 1 = lunes, 7 = domingo, igual que java.time.DayOfWeek. */
    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "dia_semana", nullable = false)
    private int diaSemana;

    @Column(name = "hora_apertura", nullable = false)
    private LocalTime horaApertura;

    @Column(name = "hora_cierre", nullable = false)
    private LocalTime horaCierre;

    protected HorarioAtencion() {
        // Requerido por JPA
    }

    public HorarioAtencion(UUID negocioId, int diaSemana, LocalTime horaApertura, LocalTime horaCierre) {
        this.negocioId = negocioId;
        this.diaSemana = diaSemana;
        this.horaApertura = horaApertura;
        this.horaCierre = horaCierre;
    }

    public UUID getId() { return id; }
    public UUID getNegocioId() { return negocioId; }
    public int getDiaSemana() { return diaSemana; }
    public LocalTime getHoraApertura() { return horaApertura; }
    public LocalTime getHoraCierre() { return horaCierre; }
}
