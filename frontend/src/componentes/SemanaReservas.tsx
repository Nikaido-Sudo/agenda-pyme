import type { Reserva } from '../api/cliente';
import { diaCorto, fechaLocal, sumarDias, tituloDia } from '../formato';
import { TarjetaReserva } from './TarjetaReserva';

interface Props {
  lunes: Date;
  hoy: string;
  reservas: Reserva[];
  proxima: Reserva | undefined;
  alAbrir: (reserva: Reserva) => void;
  alElegirDia: (dia: string) => void;
}

/** De lunes a domingo: columnas en el computador, una lista por día en el celular. */
export function SemanaReservas({ lunes, hoy, reservas, proxima, alAbrir, alElegirDia }: Props) {
  const primero = fechaLocal(lunes);
  // Una reserva que viene del domingo anterior y cruza la medianoche se muestra el lunes.
  const diaDe = (r: Reserva) => {
    const dia = fechaLocal(new Date(r.inicio));
    return dia < primero ? primero : dia;
  };

  return (
    <ol className="semana-reservas">
      {[0, 1, 2, 3, 4, 5, 6].map((n) => {
        const fecha = sumarDias(lunes, n);
        const dia = fechaLocal(fecha);
        const delDia = reservas.filter((r) => diaDe(r) === dia);
        return (
          <li key={dia}>
            <button
              type="button"
              className={dia === hoy ? 'semana-dia hoy' : 'semana-dia'}
              aria-label={`Ver ${tituloDia(fecha).toLowerCase()}`}
              onClick={() => alElegirDia(dia)}
            >
              {diaCorto(fecha)} <strong>{fecha.getDate()}</strong>
            </button>
            {delDia.length === 0 && <p className="tenue semana-libre">Sin reservas</p>}
            {delDia.map((r) => (
              <TarjetaReserva key={r.id} compacta reserva={r} proxima={r === proxima} alAbrir={() => alAbrir(r)} />
            ))}
          </li>
        );
      })}
    </ol>
  );
}
