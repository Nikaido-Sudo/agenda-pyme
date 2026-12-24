package cl.agendapyme.reserva;

import cl.agendapyme.cliente.ClienteService;
import cl.agendapyme.comun.ConflictoException;
import cl.agendapyme.comun.RecursoNoEncontradoException;
import cl.agendapyme.comun.ReglaNegocioException;
import cl.agendapyme.horario.HorarioService;
import cl.agendapyme.seguridad.UsuarioActual;
import cl.agendapyme.servicio.Servicio;
import cl.agendapyme.servicio.ServicioService;
import cl.agendapyme.usuario.Rol;
import cl.agendapyme.usuario.Usuario;
import cl.agendapyme.usuario.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Reglas de las reservas. Cada acción guarda la reserva y su registro en la bitácora en una misma transacción:
 * o quedan los dos o no queda ninguno.
 */
@Service
@Validated
@Transactional(readOnly = true)
public class ReservaService {

    /** Días que se pueden pedir en una consulta de la agenda. */
    private static final int MAXIMO_DIAS = 31;

    /** Margen para anotar a quien llega sin hora o atrasado, sin tratarlo como una reserva en el pasado. */
    private static final Duration TOLERANCIA = Duration.ofMinutes(15);

    private final ReservaRepository reservas;
    private final BitacoraRepository bitacora;
    private final ClienteService clientes;
    private final ServicioService servicios;
    private final HorarioService horarios;
    private final UsuarioRepository usuarios;

    public ReservaService(ReservaRepository reservas, BitacoraRepository bitacora, ClienteService clientes,
                          ServicioService servicios, HorarioService horarios, UsuarioRepository usuarios) {
        this.reservas = reservas;
        this.bitacora = bitacora;
        this.clientes = clientes;
        this.servicios = servicios;
        this.horarios = horarios;
        this.usuarios = usuarios;
    }

    /** Agenda una reserva. El término y el precio salen del servicio. Que la hora esté libre lo comprueba la base de datos. */
    @Transactional
    public ReservaRespuesta crear(UsuarioActual usuario, @NotNull @Valid ReservaDatos datos) {
        UUID negocioId = usuario.negocioId();
        // 1. El cliente, el profesional y el servicio deben ser de este negocio.
        clientes.exigirParaReservar(negocioId, datos.clienteId());
        exigirProfesional(negocioId, datos.profesionalId());
        Servicio servicio = exigirServicioActivo(negocioId, datos.servicioId());
        Instant fin = datos.inicio().plus(Duration.ofMinutes(servicio.getDuracionMinutos()));

        // 2. Fuera del horario o en el pasado solo puede agendar el ADMIN, como excepción.
        boolean fueraDeHorario = !horarios.estaAbierto(negocioId, datos.inicio(), fin);
        if (fueraDeHorario) {
            exigirExcepcionDeHorario(usuario, datos);
        }
        if (enElPasado(datos.inicio())) {
            exigirExcepcionDePasado(usuario, datos);
        }
        // 3. Se guarda la reserva y se anota en la bitácora.
        Reserva reserva = reservas.save(new Reserva(negocioId, usuario.id(), datos.clienteId(), datos.servicioId(),
                datos.profesionalId(), datos.inicio(), fin, servicio.getPrecioClp(), datos.notas()));
        return registrar(usuario, reserva, AccionReserva.CREAR, datos.motivo(), fueraDeHorario);
    }

    /**
     * Cambia una reserva que sigue agendada. El cliente, el profesional y el servicio se revisan solo si cambian:
     * así se puede editar una reserva cuyo servicio, por ejemplo, ya se desactivó.
     */
    @Transactional
    public ReservaRespuesta modificar(UsuarioActual usuario, UUID id, @NotNull @Valid ReservaDatos datos) {
        UUID negocioId = usuario.negocioId();
        Reserva reserva = exigirAgendada(negocioId, id);
        // Si la versión no es la misma, otra persona guardó un cambio después de que se abrió la reserva.
        if (!Objects.equals(datos.version(), reserva.getVersion())) {
            throw new ConflictoException("La reserva cambió mientras la editabas. Vuelve a abrirla");
        }
        if (!reserva.getClienteId().equals(datos.clienteId())) {
            clientes.exigirParaReservar(negocioId, datos.clienteId());
        }
        if (!reserva.getProfesionalId().equals(datos.profesionalId())) {
            exigirProfesional(negocioId, datos.profesionalId());
        }
        // Con el mismo servicio se conservan la duración y el precio acordados.
        Duration duracion = Duration.between(reserva.getInicio(), reserva.getFin());
        int precio = reserva.getPrecioClp();
        if (!reserva.getServicioId().equals(datos.servicioId())) {
            Servicio servicio = exigirServicioActivo(negocioId, datos.servicioId());
            duracion = Duration.ofMinutes(servicio.getDuracionMinutos());
            precio = servicio.getPrecioClp();
        }
        Instant fin = datos.inicio().plus(duracion);

        boolean mismaHora = reserva.getInicio().equals(datos.inicio()) && reserva.getFin().equals(fin);
        boolean fueraDeHorario = !horarios.estaAbierto(negocioId, datos.inicio(), fin);
        // Si la hora no cambia, la excepción ya fue confirmada antes.
        if (fueraDeHorario && !mismaHora) {
            exigirExcepcionDeHorario(usuario, datos);
        }
        // También si la reserva original ya pasó: modificarla cambia el historial.
        if (enElPasado(datos.inicio()) || enElPasado(reserva.getInicio())) {
            exigirExcepcionDePasado(usuario, datos);
        }
        reserva.modificar(datos.clienteId(), datos.servicioId(), datos.profesionalId(),
                datos.inicio(), fin, precio, datos.notas());
        return registrar(usuario, reserva, AccionReserva.MODIFICAR, datos.motivo(), fueraDeHorario);
    }

    /** Libera la hora del profesional. */
    @Transactional
    public ReservaRespuesta cancelar(UsuarioActual usuario, UUID id) {
        return cerrar(usuario, id, EstadoReserva.CANCELADA, AccionReserva.CANCELAR);
    }

    /** El cliente fue atendido. */
    @Transactional
    public ReservaRespuesta completar(UsuarioActual usuario, UUID id) {
        return cerrar(usuario, id, EstadoReserva.COMPLETADA, AccionReserva.COMPLETAR);
    }

    /** El cliente no llegó. */
    @Transactional
    public ReservaRespuesta marcarInasistencia(UsuarioActual usuario, UUID id) {
        return cerrar(usuario, id, EstadoReserva.NO_ASISTIO, AccionReserva.NO_ASISTIO);
    }

    /** Datos de una reserva del negocio, con los nombres del cliente, el servicio y el profesional. */
    public ReservaRespuesta obtener(UUID negocioId, UUID id) {
        return reservas.buscarRespuesta(negocioId, id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva"));
    }

    /** Reservas entre dos días, ambos incluidos, en la zona horaria del negocio. Incluye las canceladas. */
    public List<ReservaRespuesta> listar(UUID negocioId, LocalDate desde, LocalDate hasta, UUID profesionalId) {
        if (hasta.isBefore(desde) || desde.plusDays(MAXIMO_DIAS).isBefore(hasta.plusDays(1))) {
            throw new ReglaNegocioException("RANGO_INVALIDO", "El rango debe tener entre 1 y " + MAXIMO_DIAS + " días");
        }
        ZoneId zona = horarios.zona(negocioId);
        return reservas.listar(negocioId, desde.atStartOfDay(zona).toInstant(), hasta.plusDays(1).atStartOfDay(zona).toInstant())
                .stream()
                .filter(r -> profesionalId == null || profesionalId.equals(r.profesionalId()))
                .toList();
    }

    /** Historial de acciones sobre la reserva, de la más antigua a la más nueva. */
    public List<BitacoraRespuesta> bitacora(UUID negocioId, UUID reservaId) {
        // Si la reserva no existe o es de otro negocio, responde 404 en vez de una lista vacía.
        obtener(negocioId, reservaId);
        return bitacora.listar(negocioId, reservaId);
    }

    /** Pasos comunes de cancelar, completar y marcar inasistencia. Solo cancelar se permite antes de que comience. */
    private ReservaRespuesta cerrar(UsuarioActual usuario, UUID id, EstadoReserva estado, AccionReserva accion) {
        Reserva reserva = exigirAgendada(usuario.negocioId(), id);
        if (estado != EstadoReserva.CANCELADA && reserva.getInicio().isAfter(Instant.now())) {
            throw new ReglaNegocioException("AUN_NO_COMIENZA", "La reserva aún no comienza");
        }
        reserva.cambiarEstado(estado);
        boolean fueraDeHorario = !horarios.estaAbierto(usuario.negocioId(), reserva.getInicio(), reserva.getFin());
        return registrar(usuario, reserva, accion, null, fueraDeHorario);
    }

    /** Anota la acción en la bitácora y devuelve la reserva como quedó. La consulta final envía los cambios a la base, que rechaza ahí mismo una hora ocupada. */
    private ReservaRespuesta registrar(UsuarioActual usuario, Reserva reserva, AccionReserva accion,
                                       String motivo, boolean fueraDeHorario) {
        bitacora.save(new ReservaBitacora(reserva, usuario.id(), accion, motivo, fueraDeHorario));
        return obtener(usuario.negocioId(), reserva.getId());
    }

    /** Busca la reserva en el negocio, bloquea su fila y exige que no esté cerrada. */
    private Reserva exigirAgendada(UUID negocioId, UUID id) {
        Reserva reserva = reservas.findByIdAndNegocioId(id, negocioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva"));
        if (reserva.getEstado() != EstadoReserva.AGENDADA) {
            throw new ConflictoException("La reserva ya no está agendada");
        }
        return reserva;
    }

    /** Quien atiende debe ser un usuario activo del negocio, ADMIN o EMPLEADO. */
    private void exigirProfesional(UUID negocioId, UUID profesionalId) {
        usuarios.findByIdAndNegocioId(profesionalId, negocioId)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Profesional"));
    }

    /** El servicio debe ser del negocio y seguir ofreciéndose. */
    private Servicio exigirServicioActivo(UUID negocioId, UUID servicioId) {
        Servicio servicio = servicios.obtener(negocioId, servicioId);
        if (!servicio.isActivo()) {
            throw new ReglaNegocioException("SERVICIO_INACTIVO", "El servicio está inactivo");
        }
        return servicio;
    }

    /** Fuera del horario: solo el ADMIN, y confirmándolo de forma explícita. */
    private static void exigirExcepcionDeHorario(UsuarioActual usuario, ReservaDatos datos) {
        if (usuario.rol() != Rol.ADMIN) {
            throw new ReglaNegocioException("FUERA_DE_HORARIO", "Solo el ADMIN puede agendar fuera del horario de atención");
        }
        if (!Boolean.TRUE.equals(datos.confirmarFueraDeHorario())) {
            throw new ReglaNegocioException("CONFIRMAR_FUERA_DE_HORARIO", "Está fuera del horario de atención: confirma la excepción");
        }
    }

    /** En el pasado: solo el ADMIN, y escribiendo un motivo que queda en la bitácora. */
    private static void exigirExcepcionDePasado(UsuarioActual usuario, ReservaDatos datos) {
        if (usuario.rol() != Rol.ADMIN) {
            throw new ReglaNegocioException("EN_EL_PASADO", "Solo el ADMIN puede registrar o modificar reservas en el pasado");
        }
        if (datos.motivo() == null) {
            throw new ReglaNegocioException("MOTIVO_REQUERIDO", "Escribe el motivo para una reserva en el pasado");
        }
    }

    /** Una hora que pasó hace menos que la tolerancia todavía no cuenta como pasado. */
    private static boolean enElPasado(Instant inicio) {
        return inicio.isBefore(Instant.now().minus(TOLERANCIA));
    }
}
