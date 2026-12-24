import type { Reserva } from '../api/cliente';
import { hora } from '../formato';
import { ESTADOS } from './DetalleReserva';

interface Props {
  reserva: Reserva;
  /** Es la próxima en comenzar. */
  proxima: boolean;
  /** Versión angosta para las columnas de la semana. */
  compacta?: boolean;
  alAbrir: () => void;
}

export function TarjetaReserva({ reserva: r, proxima, compacta = false, alAbrir }: Props) {
  const clases = ['reserva', compacta && 'compacta', proxima && 'proxima', r.estado === 'CANCELADA' && 'cancelada'];
  return (
    <button type="button" className={clases.filter(Boolean).join(' ')} onClick={alAbrir}>
      <span className="reserva-hora">
        {hora(r.inicio)} <span>{hora(r.fin)}</span>
      </span>
      <span className="reserva-detalle">
        <span className="reserva-cliente">{r.clienteNombre}</span>
        <span className="tenue">{r.servicioNombre} con {r.profesionalNombre}</span>
      </span>
      {r.estado !== 'AGENDADA' && <span className="reserva-estado">{ESTADOS[r.estado]}</span>}
    </button>
  );
}
