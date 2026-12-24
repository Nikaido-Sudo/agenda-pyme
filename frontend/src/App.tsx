import { Navigate, Route, Routes } from 'react-router';
import { CambiarContrasena } from './paginas/CambiarContrasena';
import { Ingresar } from './paginas/Ingresar';
import { Inicio } from './paginas/Inicio';
import { Registro } from './paginas/Registro';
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
      <Route path="/" element={<Inicio />} />
      <Route path="/contrasena" element={<CambiarContrasena />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
