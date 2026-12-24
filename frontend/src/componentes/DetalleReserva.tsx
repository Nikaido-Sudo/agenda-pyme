import { useState } from 'react';
import { api, type Cierre, type Reserva } from '../api/cliente';
import { hora, precio, tituloDia } from '../formato';
import { useSesion } from '../sesion/Sesion';
import { BitacoraReserva } from './BitacoraReserva';
import { Ventana } from './Ventana';

export const ESTADOS: Record<Reserva['estado'], string> = {
  AGENDADA: 'Agendada',
  COMPLETADA: 'Completada',
  CANCELADA: 'Cancelada',
  NO_ASISTIO: 'No asistió',
};

interface Props {
  reserva: Reserva;
  alModificar: () => void;
  /** La reserva cambió de estado. */
  alCambiar: () => void;
  alCerrar: () => void;
}

export function DetalleReserva({ reserva, alModificar, alCambiar, alCerrar }: Props) {
  const esAdmin = useSesion().sesion?.rol === 'ADMIN';
  const [verBitacora, setVerBitacora] = useState(false);
  const [confirmando, setConfirmando] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const agendada = reserva.estado === 'AGENDADA';
  const comenzo = Date.parse(reserva.inicio) <= Date.now();

  async function cerrar(accion: Cierre) {
    if (enviando) return;
    setEnviando(true);
    setError(null);
    try {
      await api.cerrarReserva(reserva.id, accion);
      alCambiar();
    } catch (e) {
      setError((e as Error).message);
      setEnviando(false);
    }
  }

  return (
    <Ventana titulo={reserva.clienteNombre} alCerrar={alCerrar}>
      <dl className="datos">
        <dt>Cuándo</dt>
        <dd>{tituloDia(new Date(reserva.inicio))}, {hora(reserva.inicio)} a {hora(reserva.fin)}</dd>
        <dt>Servicio</dt>
        <dd>{reserva.servicioNombre}, {precio(reserva.precioClp)}</dd>
        <dt>Atiende</dt>
        <dd>{reserva.profesionalNombre}</dd>
        <dt>Estado</dt>
        <dd>{ESTADOS[reserva.estado]}</dd>
        {reserva.notas && <><dt>Notas</dt><dd>{reserva.notas}</dd></>}
      </dl>
      {agendada && (
        <div className="acciones">
          {error && <p className="alerta" role="alert">{error}</p>}
          {confirmando ? (
            <>
              <p>¿Cancelar esta reserva? La hora quedará libre y no se puede deshacer.</p>
              <button type="button" className="boton peligro" disabled={enviando} onClick={() => cerrar('cancelar')}>
                Sí, cancelar reserva
              </button>
              <button type="button" className="boton suave" onClick={() => setConfirmando(false)}>Mantener reserva</button>
            </>
          ) : (
            <>
              {comenzo && (
                <div className="dos">
                  <button type="button" className="boton" disabled={enviando} onClick={() => cerrar('completar')}>Completada</button>
                  <button type="button" className="boton suave" disabled={enviando} onClick={() => cerrar('no-asistio')}>No asistió</button>
                </div>
              )}
              <button type="button" className={comenzo ? 'boton suave' : 'boton'} onClick={alModificar}>Modificar</button>
              <button type="button" className="enlace-peligro" onClick={() => setConfirmando(true)}>Cancelar reserva</button>
            </>
          )}
        </div>
      )}
      {esAdmin && !confirmando && (
        <div className="acciones">
          <button type="button" className="enlace" aria-expanded={verBitacora} onClick={() => setVerBitacora(!verBitacora)}>
            {verBitacora ? 'Ocultar bitácora' : 'Ver bitácora'}
          </button>
          {verBitacora && <BitacoraReserva reservaId={reserva.id} />}
        </div>
      )}
    </Ventana>
  );
}
