import { useEffect, useState } from 'react';
import { api, type RegistroBitacora } from '../api/cliente';
import { fechaCorta, hora, precio } from '../formato';

const ACCIONES: Record<RegistroBitacora['accion'], string> = {
  CREAR: 'Creó la reserva',
  MODIFICAR: 'Modificó la reserva',
  CANCELAR: 'Canceló la reserva',
  COMPLETAR: 'La marcó como completada',
  NO_ASISTIO: 'Marcó que no asistió',
};

const cuando = (r: RegistroBitacora) => `${fechaCorta(r.inicio)}, ${hora(r.inicio)} a ${hora(r.fin)}`;

/** Cada registro guarda cómo quedó la reserva: lo que cambió sale de compararlo con el anterior. */
function cambios(actual: RegistroBitacora, anterior: RegistroBitacora | undefined): string[] {
  const datos: [string, (r: RegistroBitacora) => string][] = [
    ['Cuándo', cuando],
    ['Cliente', (r) => r.clienteNombre],
    ['Servicio', (r) => `${r.servicioNombre}, ${precio(r.precioClp)}`],
    ['Atiende', (r) => r.profesionalNombre],
  ];
  if (!anterior) return datos.map(([nombre, leer]) => `${nombre}: ${leer(actual)}`);
  if (actual.accion !== 'MODIFICAR') return [];
  const lista = datos
    .filter(([, leer]) => leer(actual) !== leer(anterior))
    .map(([nombre, leer]) => `${nombre}: antes ${leer(anterior)}; ahora ${leer(actual)}`);
  // La bitácora no guarda las notas.
  return lista.length ? lista : ['Sin cambios de hora, cliente, servicio ni profesional.'];
}

/** Solo para el ADMIN: el backend responde 403 a los demás. */
export function BitacoraReserva({ reservaId }: { reservaId: string }) {
  const [registros, setRegistros] = useState<RegistroBitacora[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let vigente = true;
    api.bitacora(reservaId).then(
      (lista) => vigente && setRegistros(lista),
      (e: Error) => vigente && setError(e.message),
    );
    return () => {
      vigente = false;
    };
  }, [reservaId]);

  if (error) return <p className="alerta" role="alert">{error}</p>;
  if (!registros) return <p className="tenue">Cargando bitácora…</p>;
  return (
    <ol className="bitacora" aria-label="Bitácora">
      {registros.map((r, i) => (
        <li key={i}>
          <p><strong>{r.usuarioNombre}</strong></p>
          <p>{ACCIONES[r.accion]}</p>
          <p className="tenue">{fechaCorta(r.fecha)}, {hora(r.fecha)}</p>
          {cambios(r, registros[i - 1]).map((texto) => <p key={texto} className="bitacora-dato">{texto}</p>)}
          {r.fueraDeHorario && <p className="bitacora-dato">Fuera del horario de atención</p>}
          {r.motivo && <p className="bitacora-dato">Motivo: {r.motivo}</p>}
        </li>
      ))}
    </ol>
  );
}
