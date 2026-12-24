import { useEffect, useId, useState } from 'react';
import { Link } from 'react-router';
import { api, ErrorApi, type Profesional, type Reserva, type Servicio } from '../api/cliente';
import { fechaLocal, hora, precio } from '../formato';
import { useSesion } from '../sesion/Sesion';
import { BuscadorCliente, type ClienteElegido } from './BuscadorCliente';
import { Campo } from './Campo';
import { useEnvio } from './useEnvio';
import { Ventana } from './Ventana';

interface Props {
  /** Día que se está viendo, AAAA-MM-DD. */
  dia: string;
  /** Al modificar. Sin ella, crea una reserva nueva. */
  reserva?: Reserva | undefined;
  alGuardar: (reserva: Reserva) => void;
  alCerrar: () => void;
}

export function FormularioReserva({ dia, reserva, alGuardar, alCerrar }: Props) {
  const esAdmin = useSesion().sesion?.rol === 'ADMIN';
  const [servicios, setServicios] = useState<Servicio[] | null>(null);
  const [profesionales, setProfesionales] = useState<Profesional[] | null>(null);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);

  const [cliente, setCliente] = useState<ClienteElegido | null>(
    reserva ? { id: reserva.clienteId, nombre: reserva.clienteNombre } : null,
  );
  const [servicioId, setServicioId] = useState(reserva?.servicioId ?? '');
  const [profesionalId, setProfesionalId] = useState(reserva?.profesionalId ?? '');
  const [fecha, setFecha] = useState(reserva ? fechaLocal(new Date(reserva.inicio)) : dia);
  const [horaInicio, setHoraInicio] = useState(reserva ? hora(reserva.inicio) : '');
  const [notas, setNotas] = useState(reserva?.notas ?? '');
  // Excepciones del ADMIN: aparecen solo cuando el backend las pide.
  const [pideConfirmar, setPideConfirmar] = useState(false);
  const [confirmado, setConfirmado] = useState(false);
  const [pideMotivo, setPideMotivo] = useState(false);
  const [motivo, setMotivo] = useState('');

  useEffect(() => {
    let vigente = true;
    Promise.all([api.serviciosActivos(), api.profesionales()]).then(
      ([listaServicios, listaProfesionales]) => {
        if (!vigente) return;
        setServicios(listaServicios);
        setProfesionales(listaProfesionales);
        setProfesionalId((actual) => actual || (listaProfesionales.find((p) => p.propio)?.id ?? ''));
      },
      (e: Error) => vigente && setErrorCarga(e.message),
    );
    return () => {
      vigente = false;
    };
  }, []);

  /** Una confirmación vale para la hora que se confirmó, no para otra. */
  function cambiarHora(cambio: () => void) {
    cambio();
    setPideConfirmar(false);
    setConfirmado(false);
    setPideMotivo(false);
  }

  const { enviar, enviando, mensaje } = useEnvio(async () => {
    if (!cliente) throw new ErrorApi(0, 'Elige un cliente o crea uno nuevo.');
    // Sin zona, la fecha y hora se leen en la del equipo, igual que como se muestran.
    const inicio = new Date(`${fecha}T${horaInicio}`);
    if (Number.isNaN(inicio.getTime())) throw new ErrorApi(0, 'Revisa la fecha y la hora.');
    const datos = {
      clienteId: cliente.id,
      servicioId,
      profesionalId,
      inicio: inicio.toISOString(),
      notas,
      ...(confirmado && { confirmarFueraDeHorario: true }),
      ...(pideMotivo && { motivo }),
      ...(reserva && { version: reserva.version }),
    };
    try {
      alGuardar(await (reserva ? api.modificarReserva(reserva.id, datos) : api.crearReserva(datos)));
    } catch (e) {
      if (e instanceof ErrorApi && e.codigo === 'CONFIRMAR_FUERA_DE_HORARIO') setPideConfirmar(true);
      if (e instanceof ErrorApi && e.codigo === 'MOTIVO_REQUERIDO') setPideMotivo(true);
      throw e;
    }
  });

  const opcionesServicio = (servicios ?? []).map((s) => ({
    id: s.id,
    texto: `${s.nombre}, ${s.duracionMinutos} min, ${precio(s.precioClp)}`,
  }));
  const opcionesProfesional = (profesionales ?? []).map((p) => ({ id: p.id, texto: p.nombre }));
  // Al modificar se conserva lo ya agendado aunque el servicio o la persona estén inactivos.
  if (reserva && servicios && !servicios.some((s) => s.id === reserva.servicioId)) {
    opcionesServicio.unshift({ id: reserva.servicioId, texto: reserva.servicioNombre });
  }
  if (reserva && profesionales && !profesionales.some((p) => p.id === reserva.profesionalId)) {
    opcionesProfesional.unshift({ id: reserva.profesionalId, texto: reserva.profesionalNombre });
  }

  return (
    <Ventana titulo={reserva ? 'Modificar reserva' : 'Nueva reserva'} alCerrar={alCerrar}>
      {errorCarga ? (
        <p className="alerta" role="alert">{errorCarga}</p>
      ) : !servicios ? (
        <p className="tenue">Cargando…</p>
      ) : opcionesServicio.length === 0 ? (
        <div className="acciones">
          <p>
            Para agendar hace falta al menos un servicio activo: define cuánto dura la reserva y su precio.
            {!esAdmin && ' Pídele al administrador que cree uno.'}
          </p>
          {esAdmin && <Link className="boton" to="/servicios">Ir a Servicios</Link>}
        </div>
      ) : (
        <form onSubmit={enviar}>
          <BuscadorCliente elegido={cliente} alElegir={setCliente} />
          <Lista etiqueta="Servicio" opciones={opcionesServicio} valor={servicioId} alCambiar={setServicioId} />
          <Lista etiqueta="Atiende" opciones={opcionesProfesional} valor={profesionalId} alCambiar={setProfesionalId} />
          <div className="dos">
            <Campo etiqueta="Fecha" type="date" required valor={fecha} alCambiar={(v) => cambiarHora(() => setFecha(v))} />
            <Campo etiqueta="Hora" type="time" required valor={horaInicio} alCambiar={(v) => cambiarHora(() => setHoraInicio(v))} />
          </div>
          <AreaTexto etiqueta="Notas (opcional)" valor={notas} alCambiar={setNotas} />
          {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
          {pideConfirmar && (
            <label className="casilla">
              <input type="checkbox" checked={confirmado} onChange={(e) => setConfirmado(e.target.checked)} />
              Agendar fuera del horario de atención
            </label>
          )}
          {pideMotivo && <AreaTexto etiqueta="Motivo" requerido valor={motivo} alCambiar={setMotivo} />}
          <button className="boton" disabled={enviando}>
            {enviando ? 'Guardando…' : reserva ? 'Guardar cambios' : 'Agendar'}
          </button>
        </form>
      )}
    </Ventana>
  );
}

interface PropsLista {
  etiqueta: string;
  opciones: { id: string; texto: string }[];
  valor: string;
  alCambiar: (valor: string) => void;
}

function Lista({ etiqueta, opciones, valor, alCambiar }: PropsLista) {
  const id = useId();
  return (
    <div className="campo">
      <label htmlFor={id}>{etiqueta}</label>
      <select id={id} required value={valor} onChange={(e) => alCambiar(e.target.value)}>
        <option value="" disabled>Elige una opción</option>
        {opciones.map((o) => <option key={o.id} value={o.id}>{o.texto}</option>)}
      </select>
    </div>
  );
}

interface PropsArea {
  etiqueta: string;
  valor: string;
  alCambiar: (valor: string) => void;
  requerido?: boolean;
}

function AreaTexto({ etiqueta, valor, alCambiar, requerido = false }: PropsArea) {
  const id = useId();
  return (
    <div className="campo">
      <label htmlFor={id}>{etiqueta}</label>
      <textarea id={id} rows={2} maxLength={500} required={requerido} value={valor} onChange={(e) => alCambiar(e.target.value)} />
    </div>
  );
}
