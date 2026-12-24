import { useEffect, useState } from 'react';
import { api, type Servicio } from '../api/cliente';
import { Barra } from '../componentes/Barra';
import { FormularioServicio } from '../componentes/FormularioServicio';
import { precio } from '../formato';
import { useSesion } from '../sesion/Sesion';

/** El ADMIN administra los servicios; el empleado solo ve los que puede agendar. */
export function Servicios() {
  const esAdmin = useSesion().sesion?.rol === 'ADMIN';
  const [servicios, setServicios] = useState<Servicio[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [vuelta, setVuelta] = useState(0);
  const [abierto, setAbierto] = useState<Servicio | 'nuevo' | null>(null);

  useEffect(() => {
    let vigente = true;
    (esAdmin ? api.servicios() : api.serviciosActivos()).then(
      (lista) => {
        if (!vigente) return;
        setServicios(lista);
        setError(null);
      },
      (e: Error) => vigente && setError(e.message),
    );
    return () => {
      vigente = false;
    };
  }, [esAdmin, vuelta]);

  return (
    <>
      <Barra />
      <main className="pagina">
        <div className="titulo-accion">
          <h1>Servicios</h1>
          {esAdmin && <button type="button" className="boton" onClick={() => setAbierto('nuevo')}>Nuevo servicio</button>}
        </div>
        {error && <p className="alerta" role="alert">{error}</p>}
        {!error && !servicios && <p className="tenue">Cargando servicios…</p>}
        {servicios?.length === 0 && (
          <p className="vacio">
            {esAdmin
              ? 'Aún no hay servicios. Crea el primero para empezar a agendar.'
              : 'Aún no hay servicios activos. Pídele al administrador que cree uno.'}
          </p>
        )}
        {servicios && servicios.length > 0 && (
          <ul className="reservas">
            {servicios.map((s) => (
              <li key={s.id}>
                {esAdmin ? (
                  <button type="button" className="servicio" onClick={() => setAbierto(s)}><Fila servicio={s} /></button>
                ) : (
                  <div className="servicio"><Fila servicio={s} /></div>
                )}
              </li>
            ))}
          </ul>
        )}
      </main>
      {abierto && (
        <FormularioServicio
          servicio={abierto === 'nuevo' ? undefined : abierto}
          alCerrar={() => setAbierto(null)}
          alGuardar={() => {
            setAbierto(null);
            setVuelta((v) => v + 1);
          }}
        />
      )}
    </>
  );
}

function Fila({ servicio }: { servicio: Servicio }) {
  return (
    <>
      <span className="reserva-detalle">
        <span className={servicio.activo ? 'reserva-cliente' : 'reserva-cliente tenue'}>{servicio.nombre}</span>
        <span className="tenue">{servicio.duracionMinutos} min</span>
      </span>
      {!servicio.activo && <span className="reserva-estado">Inactivo</span>}
      <span className="servicio-precio">{precio(servicio.precioClp)}</span>
    </>
  );
}
