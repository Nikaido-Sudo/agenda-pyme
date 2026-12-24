import { useEffect, useId, useRef, type ReactNode } from 'react';

/** Ventana sobre la página. <dialog> ya resuelve el foco, la tecla Escape y el bloqueo de lo que queda detrás. */
export function Ventana({ titulo, alCerrar, children }: { titulo: string; alCerrar: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null);
  const id = useId();

  useEffect(() => {
    const ventana = ref.current!;
    if (!ventana.open) ventana.showModal();
    return () => ventana.close();
  }, []);

  return (
    <dialog
      ref={ref}
      className="ventana"
      aria-labelledby={id}
      onCancel={(e) => {
        e.preventDefault();
        alCerrar();
      }}
    >
      <div className="ventana-cabecera">
        <h2 id={id}>{titulo}</h2>
        <button type="button" className="ventana-cerrar" aria-label="Cerrar" onClick={alCerrar}>
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m6 6 12 12M18 6 6 18" /></svg>
        </button>
      </div>
      <div className="ventana-cuerpo">{children}</div>
    </dialog>
  );
}
