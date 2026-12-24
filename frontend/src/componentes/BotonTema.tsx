import { useState } from 'react';
import { elegirTema, temaInicial } from '../tema';

/** Luna en modo claro y sol en modo oscuro: el ícono muestra a qué modo se cambia. */
export function BotonTema() {
  const [tema, setTema] = useState(temaInicial);
  const otro = tema === 'claro' ? 'oscuro' : 'claro';
  const nombre = `Cambiar a modo ${otro}`;

  function cambiar() {
    elegirTema(otro);
    setTema(otro);
  }

  return (
    <button type="button" className="boton-tema" aria-label={nombre} title={nombre} onClick={cambiar}>
      <svg viewBox="0 0 24 24" aria-hidden="true" key={tema}>
        {tema === 'claro' ? (
          <path d="M20 14.2A8.2 8.2 0 0 1 9.8 4a8.2 8.2 0 1 0 10.2 10.2Z" />
        ) : (
          <>
            <circle cx="12" cy="12" r="4" />
            <path d="M12 3v1.5M12 19.5V21M3 12h1.5M19.5 12H21M5.6 5.6l1.1 1.1M17.3 17.3l1.1 1.1M18.4 5.6l-1.1 1.1M6.7 17.3l-1.1 1.1" />
          </>
        )}
      </svg>
    </button>
  );
}
