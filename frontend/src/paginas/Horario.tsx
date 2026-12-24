import { useEffect, useState } from 'react';
import { api } from '../api/cliente';
import { Barra } from '../componentes/Barra';
import { useEnvio } from '../componentes/useEnvio';
import { aSemana, aTramos, DIAS, errorDelDia, type Semana, type TramoDia } from '../horario';
import { useSesion } from '../sesion/Sesion';

/** El ADMIN edita la semana y la guarda completa; el empleado solo la consulta. */
export function Horario() {
  const esAdmin = useSesion().sesion?.rol === 'ADMIN';
  const [semana, setSemana] = useState<Semana | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [estado, setEstado] = useState<'igual' | 'cambiado' | 'guardado'>('igual');

  useEffect(() => {
    let vigente = true;
    api.horario().then(
      ({ tramos }) => vigente && setSemana(aSemana(tramos)),
      (e: Error) => vigente && setError(e.message),
    );
    return () => {
      vigente = false;
    };
  }, []);

  const { enviar, enviando, mensaje } = useEnvio(async () => {
    if (!semana || semana.some(errorDelDia)) return;
    const { tramos } = await api.guardarHorario(aTramos(semana));
    setSemana(aSemana(tramos));
    setEstado('guardado');
  });

  function cambiarDia(indice: number, tramos: TramoDia[]) {
    setSemana((actual) => actual?.map((dia, i) => (i === indice ? tramos : dia)) ?? null);
    setEstado('cambiado');
  }

  function copiarLunes() {
    setSemana((actual) => actual?.map((dia, i) => (i >= 1 && i <= 4 ? actual[0]!.map((t) => ({ ...t })) : dia)) ?? null);
    setEstado('cambiado');
  }

  const vacia = semana?.every((dia) => dia.length === 0);

  return (
    <>
      <Barra />
      <main className="pagina">
        <div>
          <h1>Horario de atención</h1>
          {semana && (
            <p className="resumen">
              {vacia
                ? 'Sin horario definido, se puede agendar a cualquier hora.'
                : 'Fuera de este horario solo agenda el administrador, y debe confirmarlo.'}
            </p>
          )}
        </div>
        {error && <p className="alerta" role="alert">{error}</p>}
        {!error && !semana && <p className="tenue">Cargando horario…</p>}
        {semana && !esAdmin && (
          <dl className="semana">
            {semana.map((dia, i) => (
              <div key={DIAS[i]} className="dia">
                <dt>{DIAS[i]}</dt>
                <dd className={dia.length ? undefined : 'tenue'}>
                  {dia.map((t) => `${t.apertura} a ${t.cierre}`).join(', ') || 'Cerrado'}
                </dd>
              </div>
            ))}
          </dl>
        )}
        {semana && esAdmin && (
          <form onSubmit={enviar}>
            <div className="semana">
              {semana.map((dia, i) => (
                <DiaEditable
                  key={DIAS[i]}
                  nombre={DIAS[i]!}
                  tramos={dia}
                  alCambiar={(tramos) => cambiarDia(i, tramos)}
                  alCopiar={i === 0 && dia.length > 0 ? copiarLunes : undefined}
                />
              ))}
            </div>
            {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
            <div className="guardar">
              <p className="tenue" role="status">
                {estado === 'cambiado' && 'Tienes cambios sin guardar.'}
                {estado === 'guardado' && 'Horario guardado.'}
              </p>
              <button className="boton" disabled={enviando || estado !== 'cambiado' || semana.some(errorDelDia)}>
                {enviando ? 'Guardando…' : 'Guardar horario'}
              </button>
            </div>
          </form>
        )}
      </main>
    </>
  );
}

interface PropsDia {
  nombre: string;
  tramos: TramoDia[];
  alCambiar: (tramos: TramoDia[]) => void;
  alCopiar?: (() => void) | undefined;
}

function DiaEditable({ nombre, tramos, alCambiar, alCopiar }: PropsDia) {
  const error = errorDelDia(tramos);
  const poner = (n: number, cambio: Partial<TramoDia>) => alCambiar(tramos.map((t, i) => (i === n ? { ...t, ...cambio } : t)));
  // El primero trae una jornada común; los siguientes se completan a mano.
  const agregar = () => alCambiar([...tramos, tramos.length ? { apertura: '', cierre: '' } : { apertura: '09:00', cierre: '18:00' }]);

  return (
    <div className="dia" role="group" aria-label={nombre}>
      <p className="dia-nombre">{nombre}</p>
      <div className="dia-tramos">
        {tramos.length === 0 && <p className="tenue">Cerrado</p>}
        {tramos.map((t, n) => (
          <div key={n} className="tramo">
            <input type="time" className="control" required aria-label={`Apertura del tramo ${n + 1}`} value={t.apertura} onChange={(e) => poner(n, { apertura: e.target.value })} />
            <span className="tenue">a</span>
            <input type="time" className="control" required aria-label={`Cierre del tramo ${n + 1}`} value={t.cierre} onChange={(e) => poner(n, { cierre: e.target.value })} />
            <button type="button" className="ventana-cerrar" aria-label={`Quitar el tramo ${n + 1}`} onClick={() => alCambiar(tramos.filter((_, i) => i !== n))}>
              <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m6 6 12 12M18 6 6 18" /></svg>
            </button>
          </div>
        ))}
        {error && <p className="campo-error" role="alert">{error}</p>}
        <div className="dia-acciones">
          <button type="button" className="enlace" onClick={agregar}>{tramos.length ? 'Agregar otro tramo' : 'Abrir este día'}</button>
          {alCopiar && <button type="button" className="enlace" onClick={alCopiar}>Copiar de martes a viernes</button>}
        </div>
      </div>
    </div>
  );
}
