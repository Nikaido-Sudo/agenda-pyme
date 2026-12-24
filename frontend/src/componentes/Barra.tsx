import { Link } from 'react-router';
import { useSesion } from '../sesion/Sesion';
import { BotonTema } from './BotonTema';
import { Logo } from './Logo';

/** Barra superior con el modo claro u oscuro y el menú de la cuenta. */
export function Barra() {
  const { sesion, salir } = useSesion();
  return (
    <header className="barra">
      <Logo />
      <BotonTema />
      <details className="cuenta">
        <summary>
          <span className="cuenta-nombre">{sesion?.nombre}</span>
          <span className="iniciales" aria-hidden="true">{iniciales(sesion?.nombre ?? '')}</span>
        </summary>
        <div className="cuenta-menu">
          <p>{sesion?.rol === 'ADMIN' ? 'Administrador' : 'Empleado'}</p>
          <Link to="/contrasena">Cambiar contraseña</Link>
          <button type="button" onClick={salir}>Salir</button>
        </div>
      </details>
    </header>
  );
}

function iniciales(nombre: string): string {
  const palabras = nombre.trim().split(/\s+/);
  return palabras.slice(0, 2).map((p) => p.charAt(0)).join('').toUpperCase();
}
