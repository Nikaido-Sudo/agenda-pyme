import { Navigate, Route, Routes } from 'react-router';
import { Agenda } from './paginas/Agenda';
import { CambiarContrasena } from './paginas/CambiarContrasena';
import { Clientes } from './paginas/Clientes';
import { Empleados } from './paginas/Empleados';
import { Horario } from './paginas/Horario';
import { Ingresar } from './paginas/Ingresar';
import { Registro } from './paginas/Registro';
import { Servicios } from './paginas/Servicios';
import { useSesion } from './sesion/Sesion';

/** Decide qué pantallas existen según la sesión. Es comodidad, no seguridad: los permisos los aplica el backend. */
export function App() {
  const { sesion } = useSesion();

  if (!sesion) {
    return (
      <Routes>
        <Route path="/ingresar" element={<Ingresar />} />
        <Route path="/registro" element={<Registro />} />
        <Route path="*" element={<Navigate to="/ingresar" replace />} />
      </Routes>
    );
  }
  if (sesion.debeCambiarContrasena) {
    return <CambiarContrasena obligatorio />;
  }
  return (
    <Routes>
      <Route path="/" element={<Agenda />} />
      <Route path="/clientes" element={<Clientes />} />
      <Route path="/servicios" element={<Servicios />} />
      {sesion.rol === 'ADMIN' && <Route path="/empleados" element={<Empleados />} />}
      <Route path="/horario" element={<Horario />} />
      <Route path="/contrasena" element={<CambiarContrasena />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
