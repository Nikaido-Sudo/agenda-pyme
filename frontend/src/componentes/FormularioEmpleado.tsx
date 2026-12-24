import { useState } from 'react';
import { api } from '../api/cliente';
import { Campo } from './Campo';
import { ReglasContrasena, contrasenaSegura } from './ReglasContrasena';
import { useEnvio } from './useEnvio';
import { Ventana } from './Ventana';

export function FormularioEmpleado({ alGuardar, alCerrar }: { alGuardar: () => void; alCerrar: () => void }) {
  const [nombre, setNombre] = useState('');
  const [email, setEmail] = useState('');
  const [contrasenaInicial, setContrasenaInicial] = useState('');
  const { enviar, enviando, mensaje, errores } = useEnvio(async () => {
    await api.crearEmpleado({ nombre, email, contrasenaInicial });
    alGuardar();
  });

  return (
    <Ventana titulo="Nuevo empleado" alCerrar={alCerrar}>
      <form onSubmit={enviar}>
        <Campo etiqueta="Nombre" required maxLength={120} autoComplete="off" valor={nombre} alCambiar={setNombre} error={errores.nombre} />
        <Campo
          etiqueta="Correo"
          type="email"
          required
          maxLength={254}
          autoComplete="off"
          valor={email}
          alCambiar={setEmail}
          error={errores.email}
          ayuda={<span className="tenue">Con este correo ingresará. No se puede cambiar después.</span>}
        />
        <ContrasenaInicial valor={contrasenaInicial} alCambiar={setContrasenaInicial} error={errores.contrasenaInicial} />
        {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
        <button className="boton" disabled={enviando || !contrasenaSegura(contrasenaInicial)}>
          {enviando ? 'Creando…' : 'Crear empleado'}
        </button>
      </form>
    </Ventana>
  );
}

interface PropsContrasena {
  valor: string;
  alCambiar: (valor: string) => void;
  error?: string | undefined;
}

/** La que asigna el ADMIN. "new-password" evita que el navegador ofrezca la del propio ADMIN. */
export function ContrasenaInicial({ valor, alCambiar, error }: PropsContrasena) {
  return (
    <>
      <Campo
        etiqueta="Contraseña inicial"
        type="password"
        autoComplete="new-password"
        required
        valor={valor}
        alCambiar={alCambiar}
        error={error}
        ayuda={<ReglasContrasena contrasena={valor} />}
      />
      <p className="tenue">Entrégasela en persona. Al ingresar tendrá que cambiarla por una que solo conozca esa persona.</p>
    </>
  );
}
