import { createContext, use, useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { avisarFinDeSesion, usarToken, type Sesion } from '../api/cliente';

/** sessionStorage se borra al cerrar la pestaña; localStorage dejaría la sesión en equipos compartidos. */
const CLAVE = 'agenda.sesion';

interface ContextoSesion {
  sesion: Sesion | null;
  /** Motivo por el que se cerró la sesión, para mostrarlo al volver a ingresar. */
  aviso: string | null;
  iniciar: (sesion: Sesion) => void;
  salir: () => void;
}

const Contexto = createContext<ContextoSesion | null>(null);

export function useSesion(): ContextoSesion {
  const contexto = use(Contexto);
  if (!contexto) throw new Error('Falta ProveedorSesion');
  return contexto;
}

function recuperar(): Sesion | null {
  try {
    const sesion = JSON.parse(sessionStorage.getItem(CLAVE) ?? 'null') as Sesion | null;
    if (sesion && Date.parse(sesion.expiraEn) > Date.now()) {
      usarToken(sesion.token);
      return sesion;
    }
  } catch {
    // Datos dañados: se trata como si no hubiera sesión.
  }
  sessionStorage.removeItem(CLAVE);
  usarToken(null);
  return null;
}

export function ProveedorSesion({ children }: { children: ReactNode }) {
  const [sesion, setSesion] = useState(recuperar);
  const [aviso, setAviso] = useState<string | null>(null);

  const cerrar = useCallback((motivo: string | null) => {
    sessionStorage.removeItem(CLAVE);
    usarToken(null);
    setSesion(null);
    setAviso(motivo);
  }, []);

  const iniciar = useCallback((nueva: Sesion) => {
    sessionStorage.setItem(CLAVE, JSON.stringify(nueva));
    usarToken(nueva.token);
    setSesion(nueva);
    setAviso(null);
  }, []);

  const salir = useCallback(() => cerrar(null), [cerrar]);

  useEffect(() => {
    const terminar = () => cerrar('Tu sesión terminó. Vuelve a ingresar.');
    avisarFinDeSesion(terminar);
    if (!sesion) return;
    const reloj = setTimeout(terminar, Math.max(0, Date.parse(sesion.expiraEn) - Date.now()));
    return () => clearTimeout(reloj);
  }, [sesion, cerrar]);

  const valor = useMemo(() => ({ sesion, aviso, iniciar, salir }), [sesion, aviso, iniciar, salir]);
  return <Contexto value={valor}>{children}</Contexto>;
}
