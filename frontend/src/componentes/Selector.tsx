import { useEffect, useId, useRef, useState, type KeyboardEvent } from 'react';

export interface Opcion {
  id: string;
  texto: string;
}

interface Props {
  opciones: Opcion[];
  valor: string;
  alCambiar: (valor: string) => void;
  /** Para asociarlo a un <label>. Sin él, hace falta `nombre`. */
  id?: string;
  nombre?: string;
  className?: string;
}

/**
 * Lista desplegable dibujada en la página. La de <select> la dibuja el navegador, que en pantallas
 * angostas puede ponerla fuera de lugar. El foco se queda en el botón y las flechas mueven la opción activa.
 */
export function Selector({ opciones, valor, alCambiar, id, nombre, className = '' }: Props) {
  const idLista = useId();
  const caja = useRef<HTMLDivElement>(null);
  const [abierto, setAbierto] = useState(false);
  const [activa, setActiva] = useState(0);
  const elegida = opciones.find((o) => o.id === valor);

  useEffect(() => {
    if (!abierto) return;
    const afuera = (e: PointerEvent) => !caja.current?.contains(e.target as Node) && setAbierto(false);
    document.addEventListener('pointerdown', afuera);
    return () => document.removeEventListener('pointerdown', afuera);
  }, [abierto]);

  useEffect(() => {
    // jsdom no implementa scrollIntoView.
    if (abierto) document.getElementById(`${idLista}-${activa}`)?.scrollIntoView?.({ block: 'nearest' });
  }, [abierto, activa, idLista]);

  function abrir() {
    setActiva(Math.max(0, opciones.findIndex((o) => o.id === valor)));
    setAbierto(true);
  }

  function elegir(opcion: Opcion | undefined) {
    setAbierto(false);
    if (opcion && opcion.id !== valor) alCambiar(opcion.id);
  }

  function alPresionar(e: KeyboardEvent) {
    if (e.key === 'Tab') return setAbierto(false);
    const ultima = opciones.length - 1;
    const destino = { ArrowDown: Math.min(activa + 1, ultima), ArrowUp: Math.max(activa - 1, 0), Home: 0, End: ultima }[e.key];
    if (!abierto) {
      if (e.key !== 'ArrowDown' && e.key !== 'ArrowUp') return;
      abrir();
    } else if (destino !== undefined) setActiva(destino);
    else if (e.key === 'Enter' || e.key === ' ') elegir(opciones[activa]);
    else if (e.key === 'Escape') setAbierto(false);
    else return;
    // También evita que Escape cierre la ventana que contiene la lista.
    e.preventDefault();
  }

  return (
    <div ref={caja} className={`selector ${className}`} onBlur={(e) => !caja.current?.contains(e.relatedTarget) && setAbierto(false)}>
      <button
        type="button"
        id={id}
        role="combobox"
        className="selector-boton"
        aria-label={nombre}
        aria-haspopup="listbox"
        aria-expanded={abierto}
        aria-controls={abierto ? idLista : undefined}
        aria-activedescendant={abierto ? `${idLista}-${activa}` : undefined}
        onClick={() => (abierto ? setAbierto(false) : abrir())}
        onKeyDown={alPresionar}
      >
        <span className={elegida ? undefined : 'tenue'}>{elegida?.texto ?? 'Elige una opción'}</span>
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m6 9.5 6 6 6-6" /></svg>
      </button>
      {abierto && (
        // preventDefault conserva el foco en el botón al presionar una opción.
        <ul id={idLista} role="listbox" aria-label={nombre ?? 'Opciones'} className="selector-lista" onMouseDown={(e) => e.preventDefault()}>
          {opciones.map((o, i) => (
            <li
              key={o.id}
              id={`${idLista}-${i}`}
              role="option"
              aria-selected={o.id === valor}
              className={i === activa ? 'activa' : undefined}
              onPointerMove={() => i !== activa && setActiva(i)}
              onClick={() => elegir(o)}
            >
              {o.texto}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
