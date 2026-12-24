import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { api } from '../api/cliente';
import { Campo } from '../componentes/Campo';
import { MarcoAcceso } from '../componentes/MarcoAcceso';
import { ReglasContrasena, contrasenaSegura } from '../componentes/ReglasContrasena';
import { useEnvio } from '../componentes/useEnvio';
import { useSesion } from '../sesion/Sesion';

/** Obligatorio cuando la contraseña la asignó otra persona: no se puede hacer nada más hasta cambiarla. */
export function CambiarContrasena({ obligatorio = false }: { obligatorio?: boolean }) {
  const { iniciar, salir } = useSesion();
  const navegar = useNavigate();
  const [actual, setActual] = useState('');
  const [nueva, setNueva] = useState('');
  const { enviar, enviando, mensaje, errores } = useEnvio(async () => {
    iniciar(await api.cambiarContrasena(actual, nueva));
    navegar('/', { replace: true });
  });
  const repetida = nueva !== '' && nueva === actual;

  return (
    <MarcoAcceso titulo={obligatorio ? 'Crea tu propia contraseña' : 'Cambia tu contraseña'}>
      <p className="acceso-intro">
        {obligatorio
          ? 'La que usaste te la asignó otra persona. Elige una que solo tú conozcas para continuar.'
          : 'Se cerrarán tus sesiones abiertas en otros equipos.'}
      </p>
      <form onSubmit={enviar}>
        {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
        <Campo
          etiqueta="Contraseña actual"
          type="password"
          autoComplete="current-password"
          required
          valor={actual}
          alCambiar={setActual}
        />
        <Campo
          etiqueta="Contraseña nueva"
          type="password"
          autoComplete="new-password"
          required
          valor={nueva}
          alCambiar={setNueva}
          error={repetida ? 'Debe ser distinta de la actual' : errores['nueva']}
          ayuda={<ReglasContrasena contrasena={nueva} />}
        />
        <button className="boton" disabled={enviando || repetida || !contrasenaSegura(nueva)}>
          {enviando ? 'Guardando…' : 'Guardar contraseña'}
        </button>
      </form>
      <p className="acceso-pie">
        {obligatorio ? (
          <button type="button" className="enlace" onClick={salir}>Salir</button>
        ) : (
          <Link to="/">Volver sin cambiarla</Link>
        )}
      </p>
    </MarcoAcceso>
  );
}
