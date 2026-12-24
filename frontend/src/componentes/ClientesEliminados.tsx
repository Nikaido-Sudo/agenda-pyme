import { useEffect, useState } from 'react';
import { api, type ClienteEliminado } from '../api/cliente';
import { fechaCorta } from '../formato';
import { Ventana } from './Ventana';

interface Props {
  /** Se restauró al menos uno: la lista principal cambió. */
  alRestaurar: () => void;
  alCerrar: () => void;
}

/** Solo para el ADMIN. */
export function ClientesEliminados({ alRestaurar, alCerrar }: Props) {
  const [clientes, setClientes] = useState<ClienteEliminado[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [restaurando, setRestaurando] = useState<string | null>(null);

  useEffect(() => {
    let vigente = true;
    api.clientesEliminados().then(
      (lista) => vigente && setClientes(lista),
      (e: Error) => vigente && setError(e.message),
    );
    return () => {
      vigente = false;
    };
  }, []);

  async function restaurar(id: string) {
    setRestaurando(id);
    setError(null);
    try {
      await api.restaurarCliente(id);
      setClientes((lista) => lista?.filter((c) => c.id !== id) ?? null);
      alRestaurar();
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setRestaurando(null);
    }
  }

  return (
    <Ventana titulo="Clientes eliminados" alCerrar={alCerrar}>
      {error && <p className="alerta" role="alert">{error}</p>}
      {!error && !clientes && <p className="tenue">Cargando…</p>}
      {clientes?.length === 0 && <p className="tenue">No hay clientes eliminados.</p>}
      <ul className="reservas">
        {clientes?.map((c) => (
          <li key={c.id} className="servicio">
            <span className="reserva-detalle">
              <span className="reserva-cliente">{c.nombre}</span>
              <span className="tenue">Eliminado el {fechaCorta(c.eliminadoEn)}</span>
            </span>
            <button type="button" className="control" disabled={restaurando !== null} aria-label={`Restaurar a ${c.nombre}`} onClick={() => restaurar(c.id)}>
              Restaurar
            </button>
          </li>
        ))}
      </ul>
    </Ventana>
  );
}
