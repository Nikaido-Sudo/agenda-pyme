import { useEffect, useState } from 'react';
import { api, type Cliente } from '../api/cliente';
import { Barra } from '../componentes/Barra';
import { Campo } from '../componentes/Campo';
import { ClientesEliminados } from '../componentes/ClientesEliminados';
import { FormularioCliente } from '../componentes/FormularioCliente';
import { useSesion } from '../sesion/Sesion';

const MAXIMO_VISIBLE = 50;

/** Clientes del negocio, para ambos roles. Sin texto muestra todos; con texto busca por nombre o RUT. */
export function Clientes() {
  const esAdmin = useSesion().sesion?.rol === 'ADMIN';
  const [texto, setTexto] = useState('');
  const [clientes, setClientes] = useState<Cliente[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [vuelta, setVuelta] = useState(0);
  const [abierto, setAbierto] = useState<Cliente | 'nuevo' | null>(null);
  const [verEliminados, setVerEliminados] = useState(false);
  const buscado = texto.trim();

  useEffect(() => {
    // Espera a que se deje de escribir y descarta las respuestas que llegan tarde.
    let vigente = true;
    const espera = setTimeout(() => {
      (buscado ? api.buscarClientes(buscado) : api.clientes()).then(
        (lista) => {
          if (!vigente) return;
          setClientes(lista);
          setError(null);
        },
        (e: Error) => vigente && setError(e.message),
      );
    }, buscado ? 250 : 0);
    return () => {
      vigente = false;
      clearTimeout(espera);
    };
  }, [buscado, vuelta]);

  return (
    <>
      <Barra />
      <main className="pagina">
        <div className="titulo-accion">
          <h1>Clientes</h1>
          <button type="button" className="boton" onClick={() => setAbierto('nuevo')}>Nuevo cliente</button>
        </div>
        <Campo etiqueta="Buscar" type="search" placeholder="Nombre o RUT" autoComplete="off" maxLength={120} valor={texto} alCambiar={setTexto} />
        {error && <p className="alerta" role="alert">{error}</p>}
        {!error && !clientes && <p className="tenue">Cargando clientes…</p>}
        {!error && clientes?.length === 0 && (
          <p className="vacio">{buscado ? 'Ningún cliente coincide con la búsqueda.' : 'Aún no hay clientes.'}</p>
        )}
        {!error && clientes && clientes.length > 0 && (
          <ul className="reservas">
            {clientes.slice(0, MAXIMO_VISIBLE).map((c) => (
              <li key={c.id}>
                <button type="button" className="servicio" onClick={() => setAbierto(c)}>
                  <span className="reserva-detalle">
                    <span className="reserva-cliente">{c.nombre}</span>
                    <span className="tenue">{[c.telefono, c.rut].filter(Boolean).join(' · ') || 'Sin teléfono ni RUT'}</span>
                  </span>
                </button>
              </li>
            ))}
          </ul>
        )}
        {!error && clientes && clientes.length > MAXIMO_VISIBLE && (
          <p className="tenue">Se muestran {MAXIMO_VISIBLE} de {clientes.length}. Busca por nombre o RUT para encontrar a los demás.</p>
        )}
        {esAdmin && (
          <p><button type="button" className="enlace" onClick={() => setVerEliminados(true)}>Ver clientes eliminados</button></p>
        )}
      </main>
      {verEliminados && (
        <ClientesEliminados alCerrar={() => setVerEliminados(false)} alRestaurar={() => setVuelta((v) => v + 1)} />
      )}
      {abierto && (
        <FormularioCliente
          cliente={abierto === 'nuevo' ? undefined : abierto}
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
