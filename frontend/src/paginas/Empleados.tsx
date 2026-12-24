import { useEffect, useState } from 'react';
import { api, type Empleado } from '../api/cliente';
import { Barra } from '../componentes/Barra';
import { DetalleEmpleado } from '../componentes/DetalleEmpleado';
import { FormularioEmpleado } from '../componentes/FormularioEmpleado';

/** Solo para el ADMIN, que no aparece en la lista: hay uno por negocio y no se administra desde aquí. */
export function Empleados() {
  const [empleados, setEmpleados] = useState<Empleado[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [aviso, setAviso] = useState('');
  const [vuelta, setVuelta] = useState(0);
  const [abierto, setAbierto] = useState<Empleado | 'nuevo' | null>(null);

  useEffect(() => {
    let vigente = true;
    api.empleados().then(
      (lista) => {
        if (!vigente) return;
        setEmpleados(lista);
        setError(null);
      },
      (e: Error) => vigente && setError(e.message),
    );
    return () => {
      vigente = false;
    };
  }, [vuelta]);

  function abrir(cual: Empleado | 'nuevo') {
    setAviso('');
    setAbierto(cual);
  }

  function guardado(texto: string) {
    setAbierto(null);
    setAviso(texto);
    setVuelta((v) => v + 1);
  }

  return (
    <>
      <Barra />
      <main className="pagina">
        <div className="titulo-accion">
          <h1>Empleados</h1>
          <button type="button" className="boton" onClick={() => abrir('nuevo')}>Nuevo empleado</button>
        </div>
        <p className="tenue" role="status">{aviso}</p>
        {error && <p className="alerta" role="alert">{error}</p>}
        {!error && !empleados && <p className="tenue">Cargando empleados…</p>}
        {empleados?.length === 0 && <p className="vacio">Aún no hay empleados. Crea una cuenta para cada persona que atienda.</p>}
        {empleados && empleados.length > 0 && (
          <ul className="reservas">
            {empleados.map((e) => (
              <li key={e.id}>
                <button type="button" className="servicio" onClick={() => abrir(e)}>
                  <span className="reserva-detalle">
                    <span className={e.activo ? 'reserva-cliente' : 'reserva-cliente tenue'}>{e.nombre}</span>
                    <span className="tenue">{e.email}</span>
                  </span>
                  {!e.activo && <span className="reserva-estado">Inactivo</span>}
                  {e.activo && e.debeCambiarContrasena && <span className="reserva-estado">Contraseña inicial</span>}
                </button>
              </li>
            ))}
          </ul>
        )}
      </main>
      {abierto === 'nuevo' && (
        <FormularioEmpleado alCerrar={() => setAbierto(null)} alGuardar={() => guardado('Empleado creado. Entrégale su correo y su contraseña inicial.')} />
      )}
      {abierto && abierto !== 'nuevo' && (
        <DetalleEmpleado empleado={abierto} alCerrar={() => setAbierto(null)} alGuardar={guardado} />
      )}
    </>
  );
}
