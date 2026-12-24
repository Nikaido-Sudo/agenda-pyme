import { useState } from 'react';
import { Link } from 'react-router';
import { api } from '../api/cliente';
import { Campo } from '../componentes/Campo';
import { MarcoAcceso } from '../componentes/MarcoAcceso';
import { useEnvio } from '../componentes/useEnvio';
import { useSesion } from '../sesion/Sesion';

export function Ingresar() {
  const { iniciar, aviso } = useSesion();
  const [email, setEmail] = useState('');
  const [contrasena, setContrasena] = useState('');
  const { enviar, enviando, mensaje } = useEnvio(async () => iniciar(await api.ingresar(email, contrasena)));

  return (
    <MarcoAcceso titulo="Ingresa a tu agenda">
      <form onSubmit={enviar}>
        {aviso && !mensaje && <p className="aviso">{aviso}</p>}
        {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
        <Campo etiqueta="Correo" type="email" autoComplete="username" required valor={email} alCambiar={setEmail} />
        <Campo
          etiqueta="Contraseña"
          type="password"
          autoComplete="current-password"
          required
          valor={contrasena}
          alCambiar={setContrasena}
        />
        <button className="boton" disabled={enviando}>{enviando ? 'Ingresando…' : 'Ingresar'}</button>
      </form>
      <p className="acceso-pie">
        ¿Tu negocio aún no está? <Link to="/registro">Regístralo</Link>
      </p>
      <p className="acceso-pie">Si olvidaste tu contraseña, pídele a tu administrador que te asigne otra.</p>
    </MarcoAcceso>
  );
}
