import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { api, type Reserva } from '../api/cliente';
import { BotonTema } from '../componentes/BotonTema';
import { Logo } from '../componentes/Logo';
import { fechaLocal, hora, tituloDia } from '../fechas';
import { useSesion } from '../sesion/Sesion';

const ESTADOS: Record<Reserva['estado'], string> = {
  AGENDADA: 'Agendada',
  COMPLETADA: 'Completada',
  CANCELADA: 'Cancelada',
  NO_ASISTIO: 'No asistió',
};

export function Inicio() {
  const { sesion, salir } = useSesion();
  const [hoy] = useState(() => new Date());
  const [reservas, setReservas] = useState<Reserva[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let vigente = true;
    const dia = fechaLocal(hoy);
    api.reservas(dia, dia).then(
      (lista) => vigente && setReservas(lista),
      (e: Error) => vigente && setError(e.message),
    );
    return () => {
      vigente = false;
    };
  }, [hoy]);

  const activas = reservas?.filter((r) => r.estado !== 'CANCELADA') ?? [];
  const proxima = activas.find((r) => r.estado === 'AGENDADA' && Date.parse(r.inicio) > hoy.getTime());

  return (
    <>
      <header className="barra">
        <Logo />
        <BotonTema />
        <details className="cuenta">
          <summary>
            <span className="cuenta-nombre">{sesion?.nombre}</span>
            <span className="iniciales" aria-hidden="true">{iniciales(sesion?.nombre ?? '')}</span>
          </summary>
          <div className="cuenta-menu">
            <p>{sesion?.rol === 'ADMIN' ? 'Administrador' : 'Empleado'}</p>
            <Link to="/contrasena">Cambiar contraseña</Link>
            <button type="button" onClick={salir}>Salir</button>
          </div>
        </details>
      </header>
      <main className="pagina">
        <div>
          <h1>{tituloDia(hoy)}</h1>
          {activas.length > 0 && (
            <p className="resumen">
              {activas.length === 1 ? '1 reserva' : `${activas.length} reservas`}
              {proxima && <>, la próxima a las <strong>{hora(proxima.inicio)}</strong></>}
            </p>
          )}
        </div>
        {error && <p className="alerta" role="alert">{error}</p>}
        {!error && !reservas && <p className="tenue">Cargando reservas…</p>}
        {reservas?.length === 0 && <p className="vacio">No hay reservas para hoy.</p>}
        {reservas && reservas.length > 0 && (
          <ol className="reservas">
            {reservas.map((r) => (
              <li key={r.id} className={r === proxima ? 'proxima' : r.estado === 'CANCELADA' ? 'cancelada' : undefined}>
                <p className="reserva-hora">
                  {hora(r.inicio)} <span>{hora(r.fin)}</span>
                </p>
                <div className="reserva-detalle">
                  <p className="reserva-cliente">{r.clienteNombre}</p>
                  <p className="tenue">{r.servicioNombre} con {r.profesionalNombre}</p>
                </div>
                {r.estado !== 'AGENDADA' && <p className="reserva-estado">{ESTADOS[r.estado]}</p>}
              </li>
            ))}
          </ol>
        )}
      </main>
    </>
  );
}

function iniciales(nombre: string): string {
  const palabras = nombre.trim().split(/\s+/);
  return palabras.slice(0, 2).map((p) => p.charAt(0)).join('').toUpperCase();
}
