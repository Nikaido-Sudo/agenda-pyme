import { Link, NavLink } from 'react-router';
import { useSesion } from '../sesion/Sesion';
import { BotonTema } from './BotonTema';
import { Logo } from './Logo';

/** Barra superior con el menú de secciones (que en el celular va abajo), el modo claro u oscuro y el menú de la cuenta. */
export function Barra() {
  const { sesion, salir } = useSesion();
  return (
    <header className="barra">
      <Logo nombre={sesion?.negocio} />
      <nav className="menu" aria-label="Secciones">
        <NavLink to="/" end>
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4.5 6.5h15v13h-15zM4.5 10.5h15M8.5 4v3M15.5 4v3" /></svg>
          Agenda
        </NavLink>
        <NavLink to="/clientes">
          <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="3.75" /><path d="M4.75 20c.6-3.8 3.4-5.75 7.25-5.75S18.65 16.2 19.25 20" /></svg>
          Clientes
        </NavLink>
        <NavLink to="/servicios">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12.5 4H20v7.5L11.5 20 4 12.5zM16 8h.01" /></svg>
          Servicios
        </NavLink>
      </nav>
      <BotonTema />
      <details className="cuenta">
        <summary>
          <span className="cuenta-nombre">{sesion?.nombre}</span>
          <span className="iniciales" aria-hidden="true">{iniciales(sesion?.nombre ?? '')}</span>
        </summary>
        <div className="cuenta-menu">
          <p>{sesion?.rol === 'ADMIN' ? 'Administrador' : 'Empleado'}</p>
          {sesion?.rol === 'ADMIN' && <Link to="/empleados">Empleados</Link>}
          <Link to="/horario">Horario de atención</Link>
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
