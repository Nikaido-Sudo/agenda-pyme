import type { ReactNode } from 'react';
import { BotonTema } from './BotonTema';
import { Logo } from './Logo';

/** Marco de las pantallas de acceso: una foto a pantalla completa y el formulario en una tarjeta sólida. */
export function MarcoAcceso({ titulo, children }: { titulo: string; children: ReactNode }) {
  return (
    <div className="acceso">
      <main className="acceso-tarjeta">
        <div className="acceso-cabecera">
          <Logo />
          <BotonTema />
        </div>
        <h1>{titulo}</h1>
        {children}
      </main>
    </div>
  );
}
