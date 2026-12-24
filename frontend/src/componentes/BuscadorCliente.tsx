import { useEffect, useState } from 'react';
import { api, ErrorApi, pareceRut, type Cliente } from '../api/cliente';
import { Campo } from './Campo';

export type ClienteElegido = Pick<Cliente, 'id' | 'nombre'>;

interface Props {
  elegido: ClienteElegido | null;
  alElegir: (cliente: ClienteElegido | null) => void;
}

/** Busca un cliente por nombre o RUT, y permite crearlo sin salir de la reserva. */
export function BuscadorCliente({ elegido, alElegir }: Props) {
  const [texto, setTexto] = useState('');
  const [resultados, setResultados] = useState<Cliente[] | null>(null);
  const [creando, setCreando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const buscado = texto.trim();

  useEffect(() => {
    setResultados(null);
    setError(null);
    if (buscado.length < 2) return;
    // Espera a que se deje de escribir y descarta las respuestas que llegan tarde.
    let vigente = true;
    const espera = setTimeout(() => {
      api.buscarClientes(buscado).then(
        (lista) => vigente && setResultados(lista),
        (e: Error) => vigente && setError(e.message),
      );
    }, 250);
    return () => {
      vigente = false;
      clearTimeout(espera);
    };
  }, [buscado]);

  function elegir(cliente: Cliente) {
    alElegir({ id: cliente.id, nombre: cliente.nombre });
    setCreando(false);
    setTexto('');
  }

  if (elegido) {
    return (
      <div className="campo">
        <span className="campo-titulo">Cliente</span>
        <div className="elegido">
          <span>{elegido.nombre}</span>
          <button type="button" className="enlace" onClick={() => alElegir(null)}>Cambiar</button>
        </div>
      </div>
    );
  }
  if (creando) {
    return <NuevoCliente texto={buscado} alCrear={elegir} alVolver={() => setCreando(false)} />;
  }
  return (
    <div>
      <Campo
        etiqueta="Cliente"
        placeholder="Nombre o RUT"
        autoComplete="off"
        maxLength={120}
        valor={texto}
        alCambiar={setTexto}
        error={error ?? undefined}
      />
      {resultados && (
        <ul className="resultados">
          {resultados.slice(0, 6).map((c) => (
            <li key={c.id}>
              <button type="button" onClick={() => elegir(c)}>
                {c.nombre} {(c.telefono ?? c.rut) && <span className="tenue">{c.telefono ?? c.rut}</span>}
              </button>
            </li>
          ))}
          <li>
            <button type="button" onClick={() => setCreando(true)}>
              {resultados.length === 0 && <span className="tenue">Sin resultados. </span>}
              <strong>Crear cliente nuevo</strong>
            </button>
          </li>
        </ul>
      )}
    </div>
  );
}

interface PropsNuevo {
  texto: string;
  alCrear: (cliente: Cliente) => void;
  alVolver: () => void;
}

/** No es un <form>: está dentro del formulario de la reserva y HTML no permite anidarlos. */
function NuevoCliente({ texto, alCrear, alVolver }: PropsNuevo) {
  const esRut = pareceRut(texto);
  const [nombre, setNombre] = useState(esRut ? '' : texto);
  const [rut, setRut] = useState(esRut ? texto : '');
  const [telefono, setTelefono] = useState('');
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);

  async function guardar() {
    if (guardando) return;
    setGuardando(true);
    setError(null);
    try {
      alCrear(await api.crearCliente({ nombre, rut, telefono }));
    } catch (e) {
      setError(e instanceof ErrorApi ? e : new ErrorApi(0, 'Ocurrió un error inesperado.'));
      setGuardando(false);
    }
  }

  return (
    <div
      className="nuevo-cliente"
      role="group"
      aria-label="Cliente nuevo"
      onKeyDown={(e) => {
        // Enter guarda el cliente; sin esto enviaría la reserva incompleta.
        if (e.key === 'Enter' && e.target instanceof HTMLInputElement) {
          e.preventDefault();
          void guardar();
        }
      }}
    >
      {error && <p className="alerta" role="alert">{error.message}</p>}
      <Campo etiqueta="Nombre del cliente" autoComplete="off" maxLength={120} valor={nombre} alCambiar={setNombre} error={error?.errores.nombre} />
      <div className="dos">
        <Campo etiqueta="RUT (opcional)" autoComplete="off" maxLength={12} valor={rut} alCambiar={setRut} error={error?.errores.rut} />
        <Campo etiqueta="Teléfono (opcional)" type="tel" autoComplete="off" maxLength={20} valor={telefono} alCambiar={setTelefono} error={error?.errores.telefono} />
      </div>
      <button type="button" className="boton suave" disabled={guardando || !nombre.trim()} onClick={guardar}>
        {guardando ? 'Guardando…' : 'Guardar cliente'}
      </button>
      <button type="button" className="enlace" onClick={alVolver}>Volver a buscar</button>
    </div>
  );
}
