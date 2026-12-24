import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router';
import { api, type Profesional, type Reserva } from '../api/cliente';
import { Barra } from '../componentes/Barra';
import { DetalleReserva } from '../componentes/DetalleReserva';
import { FormularioReserva } from '../componentes/FormularioReserva';
import { Selector } from '../componentes/Selector';
import { SemanaReservas } from '../componentes/SemanaReservas';
import { TarjetaReserva } from '../componentes/TarjetaReserva';
import { desdeFechaLocal, fechaLocal, hora, lunesDe, sumarDias, tituloDia, tituloSemana } from '../formato';

type Abierta = { tipo: 'nueva' } | { tipo: 'detalle' | 'modificar'; reserva: Reserva };

/**
 * Reservas de un día o de una semana, con filtro por profesional. Todo va en la URL
 * (?dia=AAAA-MM-DD&vista=semana&profesional=id), para que funcionen el botón Atrás y la recarga.
 */
export function Agenda() {
  const [parametros, setParametros] = useSearchParams();
  const ahora = new Date();
  const hoy = fechaLocal(ahora);
  const fecha = desdeFechaLocal(parametros.get('dia')) ?? ahora;
  const dia = fechaLocal(fecha);
  const semanal = parametros.get('vista') === 'semana';
  const profesionalId = parametros.get('profesional') ?? '';
  const lunes = lunesDe(fecha);
  const desde = semanal ? fechaLocal(lunes) : dia;
  const hasta = semanal ? fechaLocal(sumarDias(lunes, 6)) : dia;
  const incluyeHoy = desde <= hoy && hoy <= hasta;

  // Guarda a qué rango pertenece la lista, para no mostrar reservas de un día bajo el título de otro.
  const rango = `${desde}/${hasta}`;
  const [carga, setCarga] = useState<{ rango: string; reservas?: Reserva[]; error?: string } | null>(null);
  const [vuelta, setVuelta] = useState(0);
  const [profesionales, setProfesionales] = useState<Profesional[]>([]);
  const [abierta, setAbierta] = useState<Abierta | null>(null);

  useEffect(() => {
    let vigente = true;
    api.reservas(desde, hasta).then(
      (reservas) => vigente && setCarga({ rango: `${desde}/${hasta}`, reservas }),
      (e: Error) => vigente && setCarga({ rango: `${desde}/${hasta}`, error: e.message }),
    );
    return () => {
      vigente = false;
    };
  }, [desde, hasta, vuelta]);

  useEffect(() => {
    let vigente = true;
    // Si falla, la agenda sirve igual: solo falta el filtro.
    api.profesionales().then((lista) => vigente && setProfesionales(lista), () => {});
    return () => {
      vigente = false;
    };
  }, []);

  /** Un valor vacío quita el parámetro de la URL. */
  function ir(cambios: { dia?: string; vista?: string; profesional?: string }) {
    const nuevos = new URLSearchParams(parametros);
    for (const [clave, valor] of Object.entries(cambios)) {
      if (valor && !(clave === 'dia' && valor === hoy)) nuevos.set(clave, valor);
      else nuevos.delete(clave);
    }
    if (nuevos.toString() !== parametros.toString()) setParametros(nuevos);
  }

  function actualizar() {
    setAbierta(null);
    setVuelta((v) => v + 1);
  }

  const { reservas: todas, error } = carga?.rango === rango ? carga : {};
  const reservas = todas?.filter((r) => !profesionalId || r.profesionalId === profesionalId);
  const activas = reservas?.filter((r) => r.estado !== 'CANCELADA') ?? [];
  const proxima = incluyeHoy
    ? activas.find((r) => r.estado === 'AGENDADA' && Date.parse(r.inicio) > ahora.getTime())
    : undefined;

  // Quien ya no está activo sigue en el filtro si tiene reservas en lo que se está viendo.
  const opciones = new Map(profesionales.map((p) => [p.id, p.propio ? `${p.nombre} (tú)` : p.nombre]));
  todas?.forEach((r) => opciones.has(r.profesionalId) || opciones.set(r.profesionalId, r.profesionalNombre));

  const paso = semanal ? 7 : 1;
  const unidad = semanal ? 'Semana' : 'Día';
  const alAbrir = (reserva: Reserva) => setAbierta({ tipo: 'detalle', reserva });

  return (
    <>
      <Barra />
      <main className={semanal ? 'pagina ancha' : 'pagina'}>
        <div className="agenda-cabecera">
          <div>
            <h1>{semanal ? tituloSemana(lunes) : tituloDia(fecha)}</h1>
            {activas.length > 0 && (
              <p className="resumen">
                {activas.length === 1 ? '1 reserva' : `${activas.length} reservas`}
                {proxima && !semanal && <>, la próxima a las <strong>{hora(proxima.inicio)}</strong></>}
              </p>
            )}
          </div>
          <div className="agenda-controles">
            <button type="button" className="control flecha" aria-label={`${unidad} anterior`} onClick={() => ir({ dia: fechaLocal(sumarDias(fecha, -paso)) })}>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m14.5 6-6 6 6 6" /></svg>
            </button>
            <button type="button" className="control" disabled={incluyeHoy} onClick={() => ir({ dia: hoy })}>Hoy</button>
            <button type="button" className="control flecha" aria-label={`${unidad} siguiente`} onClick={() => ir({ dia: fechaLocal(sumarDias(fecha, paso)) })}>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m9.5 6 6 6-6 6" /></svg>
            </button>
            <input
              type="date"
              className="control"
              aria-label="Ir a una fecha"
              value={dia}
              onChange={(e) => desdeFechaLocal(e.target.value) && ir({ dia: e.target.value })}
            />
            <div className="vistas" role="group" aria-label="Vista">
              <button type="button" aria-pressed={!semanal} onClick={() => ir({ vista: '' })}>Día</button>
              <button type="button" aria-pressed={semanal} onClick={() => ir({ vista: 'semana' })}>Semana</button>
            </div>
            {(opciones.size > 1 || profesionalId) && (
              <Selector
                className="filtro"
                nombre="Filtrar por profesional"
                opciones={[
                  { id: '', texto: 'Todo el equipo' },
                  ...[...opciones].map(([id, texto]) => ({ id, texto })),
                  ...(profesionalId && !opciones.has(profesionalId) ? [{ id: profesionalId, texto: 'Otra persona' }] : []),
                ]}
                valor={profesionalId}
                alCambiar={(profesional) => ir({ profesional })}
              />
            )}
          </div>
          <button type="button" className="boton" onClick={() => setAbierta({ tipo: 'nueva' })}>Nueva reserva</button>
        </div>
        {error && <p className="alerta" role="alert">{error}</p>}
        {!error && !reservas && <p className="tenue">Cargando reservas…</p>}
        {reservas && semanal && (
          <SemanaReservas
            lunes={lunes}
            hoy={hoy}
            reservas={reservas}
            proxima={proxima}
            alAbrir={alAbrir}
            alElegirDia={(elegido) => ir({ dia: elegido, vista: '' })}
          />
        )}
        {reservas?.length === 0 && !semanal && (
          <p className="vacio">{dia === hoy ? 'No hay reservas para hoy.' : 'No hay reservas para este día.'}</p>
        )}
        {reservas && reservas.length > 0 && !semanal && (
          <ol className="reservas">
            {reservas.map((r) => (
              <li key={r.id}><TarjetaReserva reserva={r} proxima={r === proxima} alAbrir={() => alAbrir(r)} /></li>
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
            // Lo recién guardado siempre queda a la vista, aunque sea de otro día u otra persona.
            ir({
              dia: fechaLocal(new Date(guardada.inicio)),
              profesional: guardada.profesionalId === profesionalId ? profesionalId : '',
            });
          }}
        />
      )}
    </>
  );
}
