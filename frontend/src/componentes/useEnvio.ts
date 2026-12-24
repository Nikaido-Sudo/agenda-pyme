import { useState, type FormEvent } from 'react';
import { ErrorApi } from '../api/cliente';

/** Estado común de un formulario: evita envíos dobles y separa el error general de los de cada campo. */
export function useEnvio(accion: () => Promise<unknown>) {
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);

  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    if (enviando) return;
    setEnviando(true);
    setError(null);
    try {
      await accion();
    } catch (e) {
      setError(e instanceof ErrorApi ? e : new ErrorApi(0, 'Ocurrió un error inesperado.'));
    } finally {
      setEnviando(false);
    }
  }

  return { enviar, enviando, mensaje: error?.message, errores: error?.errores ?? {} };
}
