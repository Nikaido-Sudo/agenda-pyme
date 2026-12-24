import { useState } from 'react';
import { Link } from 'react-router';
import { api } from '../api/cliente';
import { Campo } from '../componentes/Campo';
import { MarcoAcceso } from '../componentes/MarcoAcceso';
import { ReglasContrasena, contrasenaSegura } from '../componentes/ReglasContrasena';
import { useEnvio } from '../componentes/useEnvio';
import { useSesion } from '../sesion/Sesion';

export function Registro() {
  const { iniciar } = useSesion();
  const [nombreNegocio, setNombreNegocio] = useState('');
  const [nombreUsuario, setNombreUsuario] = useState('');
  const [email, setEmail] = useState('');
  const [contrasena, setContrasena] = useState('');
  const { enviar, enviando, mensaje, errores } = useEnvio(async () => {
    await api.registrar({ nombreNegocio, nombreUsuario, email, contrasena });
    iniciar(await api.ingresar(email, contrasena));
  });

  return (
    <MarcoAcceso titulo="Registra tu negocio">
      <p className="acceso-intro">Quedarás como administrador. Después podrás agregar a tus empleados.</p>
      <form onSubmit={enviar}>
        {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
        <Campo
          etiqueta="Nombre del negocio"
          autoComplete="organization"
          required
          maxLength={120}
          valor={nombreNegocio}
          alCambiar={setNombreNegocio}
          error={errores['nombreNegocio']}
        />
        <Campo
          etiqueta="Tu nombre"
          autoComplete="name"
          required
          maxLength={120}
          valor={nombreUsuario}
          alCambiar={setNombreUsuario}
          error={errores['nombreUsuario']}
        />
        <Campo
          etiqueta="Correo"
          type="email"
          autoComplete="username"
          required
          maxLength={254}
          valor={email}
          alCambiar={setEmail}
          error={errores['email']}
        />
        <Campo
          etiqueta="Contraseña"
          type="password"
          autoComplete="new-password"
          required
          valor={contrasena}
          alCambiar={setContrasena}
          error={errores['contrasena']}
          ayuda={<ReglasContrasena contrasena={contrasena} />}
        />
        <button className="boton" disabled={enviando || !contrasenaSegura(contrasena)}>
          {enviando ? 'Registrando…' : 'Registrar negocio'}
        </button>
      </form>
      <p className="acceso-pie">
        ¿Ya tienes cuenta? <Link to="/ingresar">Ingresa</Link>
      </p>
    </MarcoAcceso>
  );
}
