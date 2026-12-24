import { useState } from 'react';
import { api, type Empleado } from '../api/cliente';
import { ContrasenaInicial } from './FormularioEmpleado';
import { contrasenaSegura } from './ReglasContrasena';
import { useEnvio } from './useEnvio';
import { Ventana } from './Ventana';

interface Props {
  empleado: Empleado;
  /** Recibe el aviso que se muestra sobre la lista. */
  alGuardar: (aviso: string) => void;
  alCerrar: () => void;
}

export function DetalleEmpleado({ empleado, alGuardar, alCerrar }: Props) {
  const { id, nombre, usuario, email, activo, debeCambiarContrasena } = empleado;
  const [paso, setPaso] = useState<'ver' | 'contrasena' | 'desactivar'>('ver');
  const [contrasena, setContrasena] = useState('');

  const restablecido = useEnvio(async () => {
    await api.restablecerContrasena(id, contrasena);
    alGuardar(`${nombre} tiene una nueva contraseña inicial.`);
  });
  const estado = useEnvio(async () => {
    await (activo ? api.desactivarEmpleado(id) : api.activarEmpleado(id));
    alGuardar(activo ? `${nombre} ya no puede ingresar.` : `${nombre} puede ingresar de nuevo.`);
  });

  if (paso === 'contrasena') {
    return (
      <Ventana key={paso} titulo="Nueva contraseña inicial" alCerrar={alCerrar}>
        <form onSubmit={restablecido.enviar}>
          <p>Para {nombre}. La anterior dejará de servir y se cerrarán sus sesiones abiertas.</p>
          <ContrasenaInicial valor={contrasena} alCambiar={setContrasena} error={restablecido.errores.contrasenaInicial} />
          {restablecido.mensaje && <p className="alerta" role="alert">{restablecido.mensaje}</p>}
          <div className="acciones">
            <button className="boton" disabled={restablecido.enviando || !contrasenaSegura(contrasena)}>Asignar contraseña</button>
            <button type="button" className="boton suave" onClick={() => setPaso('ver')}>Volver</button>
          </div>
        </form>
      </Ventana>
    );
  }

  if (paso === 'desactivar') {
    return (
      <Ventana key={paso} titulo={`¿Desactivar a ${nombre}?`} alCerrar={alCerrar}>
        <form onSubmit={estado.enviar}>
          <p>Se cerrará su sesión, no podrá ingresar y no se le podrán asignar reservas nuevas.</p>
          <p>Las que ya tiene agendadas siguen a su nombre: revísalas en la agenda para reasignarlas o cancelarlas.</p>
          {estado.mensaje && <p className="alerta" role="alert">{estado.mensaje}</p>}
          <div className="acciones">
            <button className="boton peligro" disabled={estado.enviando}>Sí, desactivar</button>
            <button type="button" className="boton suave" onClick={() => setPaso('ver')}>Volver</button>
          </div>
        </form>
      </Ventana>
    );
  }

  return (
    <Ventana key={paso} titulo={nombre} alCerrar={alCerrar}>
      <dl className="datos">
        <dt>Usuario</dt>
        <dd>{usuario}</dd>
        <dt>Correo</dt>
        <dd>{email ?? 'Sin correo'}</dd>
        <dt>Estado</dt>
        <dd>{activo ? 'Activo' : 'Inactivo, no puede ingresar'}</dd>
        <dt>Contraseña</dt>
        <dd>{debeCambiarContrasena ? 'Inicial, aún no la cambia' : 'Propia'}</dd>
      </dl>
      <form className="acciones" onSubmit={estado.enviar}>
        {estado.mensaje && <p className="alerta" role="alert">{estado.mensaje}</p>}
        {!activo && <button className="boton" disabled={estado.enviando}>Activar empleado</button>}
        <button type="button" className="boton suave" onClick={() => setPaso('contrasena')}>Asignar otra contraseña</button>
        {activo && <button type="button" className="enlace-peligro" onClick={() => setPaso('desactivar')}>Desactivar empleado</button>}
      </form>
    </Ventana>
  );
}
