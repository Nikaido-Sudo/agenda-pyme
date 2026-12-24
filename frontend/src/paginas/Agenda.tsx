import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router';
import { api, type Reserva } from '../api/cliente';
import { Barra } from '../componentes/Barra';
import { DetalleReserva, ESTADOS } from '../componentes/DetalleReserva';
import { FormularioReserva } from '../componentes/FormularioReserva';
import { desdeFechaLocal, fechaLocal, hora, sumarDias, tituloDia } from '../formato';

type Abierta = { tipo: 'nueva' } | { tipo: 'detalle' | 'modificar'; reserva: Reserva };

/** Reservas de un día. El día va en la URL (?dia=AAAA-MM-DD), para que funcione el botón Atrás. */
export function Agenda() {
  const [parametros, setParametros] = useSearchParams();
  const ahora = new Date();
  const hoy = fechaLocal(ahora);
  const fecha = desdeFechaLocal(parametros.get('dia')) ?? ahora;
  const dia = fechaLocal(fecha);

  // Guarda a qué día pertenece la lista, para no mostrar reservas de un día bajo el título de otro.
  const [carga, setCarga] = useState<{ dia: string; reservas?: Reserva[]; error?: string } | null>(null);
  const [vuelta, setVuelta] = useState(0);
  const [abierta, setAbierta] = useState<Abierta | null>(null);

  useEffect(() => {
    let vigente = true;
    api.reservas(dia, dia).then(
      (reservas) => vigente && setCarga({ dia, reservas }),
      (e: Error) => vigente && setCarga({ dia, error: e.message }),
    );
    return () => {
      vigente = false;
    };
  }, [dia, vuelta]);

  function irA(nuevo: string) {
    if (nuevo !== dia) setParametros(nuevo === hoy ? {} : { dia: nuevo });
  }

  function actualizar() {
    setAbierta(null);
    setVuelta((v) => v + 1);
  }

  const { reservas, error } = carga?.dia === dia ? carga : {};
  const activas = reservas?.filter((r) => r.estado !== 'CANCELADA') ?? [];
  const proxima =
    dia === hoy ? activas.find((r) => r.estado === 'AGENDADA' && Date.parse(r.inicio) > ahora.getTime()) : undefined;

  return (
    <>
      <Barra />
      <main className="pagina">
        <div className="agenda-cabecera">
          <div>
            <h1>{tituloDia(fecha)}</h1>
            {activas.length > 0 && (
              <p className="resumen">
                {activas.length === 1 ? '1 reserva' : `${activas.length} reservas`}
                {proxima && <>, la próxima a las <strong>{hora(proxima.inicio)}</strong></>}
              </p>
            )}
          </div>
          <div className="agenda-controles">
            <button type="button" className="control flecha" aria-label="Día anterior" onClick={() => irA(fechaLocal(sumarDias(fecha, -1)))}>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m14.5 6-6 6 6 6" /></svg>
            </button>
            <button type="button" className="control" disabled={dia === hoy} onClick={() => irA(hoy)}>Hoy</button>
            <button type="button" className="control flecha" aria-label="Día siguiente" onClick={() => irA(fechaLocal(sumarDias(fecha, 1)))}>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m9.5 6 6 6-6 6" /></svg>
            </button>
            <input
              type="date"
              className="control"
              aria-label="Ir a una fecha"
              value={dia}
              onChange={(e) => desdeFechaLocal(e.target.value) && irA(e.target.value)}
            />
            <button type="button" className="boton" onClick={() => setAbierta({ tipo: 'nueva' })}>Nueva reserva</button>
          </div>
        </div>
        {error && <p className="alerta" role="alert">{error}</p>}
        {!error && !reservas && <p className="tenue">Cargando reservas…</p>}
        {reservas?.length === 0 && (
          <p className="vacio">{dia === hoy ? 'No hay reservas para hoy.' : 'No hay reservas para este día.'}</p>
        )}
        {reservas && reservas.length > 0 && (
          <ol className="reservas">
            {reservas.map((r) => (
              <li key={r.id}>
                <button
                  type="button"
                  className={`reserva${r === proxima ? ' proxima' : r.estado === 'CANCELADA' ? ' cancelada' : ''}`}
                  onClick={() => setAbierta({ tipo: 'detalle', reserva: r })}
                >
                  <span className="reserva-hora">
                    {hora(r.inicio)} <span>{hora(r.fin)}</span>
                  </span>
                  <span className="reserva-detalle">
                    <span className="reserva-cliente">{r.clienteNombre}</span>
                    <span className="tenue">{r.servicioNombre} con {r.profesionalNombre}</span>
                  </span>
                  {r.estado !== 'AGENDADA' && <span className="reserva-estado">{ESTADOS[r.estado]}</span>}
                </button>
              </li>
            ))}
          </ol>
        )}
      </main>
      {abierta?.tipo === 'detalle' && (
        <DetalleReserva
          reserva={abierta.reserva}
          alModificar={() => setAbierta({ tipo: 'modificar', reserva: abierta.reserva })}
          alCambiar={actualizar}
          alCerrar={actualizar}
        />
      )}
      {(abierta?.tipo === 'nueva' || abierta?.tipo === 'modificar') && (
        <FormularioReserva
          dia={dia}
          reserva={abierta.tipo === 'modificar' ? abierta.reserva : undefined}
          alCerrar={actualizar}
          alGuardar={(guardada) => {
            actualizar();
            irA(fechaLocal(new Date(guardada.inicio)));
          }}
        />
      )}
    </>
  );
}
