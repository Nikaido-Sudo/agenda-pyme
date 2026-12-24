package cl.agendapyme.reserva;

/** Estados de una reserva. Solo una AGENDADA se puede modificar o cerrar; los otros tres son definitivos. */
public enum EstadoReserva {
    /** Pendiente de atención. */
    AGENDADA,
    /** El cliente fue atendido. */
    COMPLETADA,
    /** Se anuló. Es el único estado que libera la hora del profesional. */
    CANCELADA,
    /** El cliente no llegó. */
    NO_ASISTIO
}
