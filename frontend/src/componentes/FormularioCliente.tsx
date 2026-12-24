import { useState } from 'react';
import { api, type Cliente } from '../api/cliente';
import { useSesion } from '../sesion/Sesion';
import { AreaTexto } from './AreaTexto';
import { Campo } from './Campo';
import { useEnvio } from './useEnvio';
import { Ventana } from './Ventana';

interface Props {
  /** Al editar. Sin él, crea un cliente nuevo. */
  cliente?: Cliente | undefined;
  alGuardar: () => void;
  alCerrar: () => void;
}

export function FormularioCliente({ cliente, alGuardar, alCerrar }: Props) {
  const esAdmin = useSesion().sesion?.rol === 'ADMIN';
  const [confirmando, setConfirmando] = useState(false);
  const [nombre, setNombre] = useState(cliente?.nombre ?? '');
  const [rut, setRut] = useState(cliente?.rut ?? '');
  const [telefono, setTelefono] = useState(cliente?.telefono ?? '');
  const [email, setEmail] = useState(cliente?.email ?? '');
  const [notas, setNotas] = useState(cliente?.notas ?? '');

  const { enviar, enviando, mensaje, errores } = useEnvio(async () => {
    // Al editar, el backend reemplaza todos los datos: hay que enviarlos completos.
    const datos = { nombre, rut, telefono, email, notas };
    await (cliente ? api.modificarCliente(cliente.id, datos) : api.crearCliente(datos));
    alGuardar();
  });

  const eliminado = useEnvio(async () => {
    if (!cliente) return;
    await api.eliminarCliente(cliente.id);
    alGuardar();
  });

  if (cliente && confirmando) {
    return (
      <Ventana titulo={`¿Eliminar a ${cliente.nombre}?`} alCerrar={alCerrar}>
        <form onSubmit={eliminado.enviar}>
          <p>Dejará de aparecer en la lista y no se le podrá agendar. Sus reservas anteriores se conservan, y puedes restaurarlo cuando quieras.</p>
          {eliminado.mensaje && <p className="alerta" role="alert">{eliminado.mensaje}</p>}
          <div className="acciones">
            <button className="boton peligro" disabled={eliminado.enviando}>Sí, eliminar</button>
            <button type="button" className="boton suave" onClick={() => setConfirmando(false)}>Volver</button>
          </div>
        </form>
      </Ventana>
    );
  }

  return (
    <Ventana titulo={cliente ? 'Editar cliente' : 'Nuevo cliente'} alCerrar={alCerrar}>
      <form onSubmit={enviar}>
        <Campo etiqueta="Nombre" required maxLength={120} autoComplete="off" valor={nombre} alCambiar={setNombre} error={errores.nombre} />
        <div className="dos">
          <Campo etiqueta="RUT (opcional)" maxLength={12} autoComplete="off" valor={rut} alCambiar={setRut} error={errores.rut} />
          <Campo etiqueta="Teléfono (opcional)" type="tel" maxLength={20} autoComplete="off" valor={telefono} alCambiar={setTelefono} error={errores.telefono} />
        </div>
        <Campo etiqueta="Correo (opcional)" type="email" maxLength={254} autoComplete="off" valor={email} alCambiar={setEmail} error={errores.email} />
        <AreaTexto etiqueta="Notas (opcional)" valor={notas} alCambiar={setNotas} />
        {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
        <button className="boton" disabled={enviando}>
          {enviando ? 'Guardando…' : cliente ? 'Guardar cambios' : 'Crear cliente'}
        </button>
        {cliente && esAdmin && (
          <button type="button" className="enlace-peligro" onClick={() => setConfirmando(true)}>Eliminar cliente</button>
        )}
      </form>
    </Ventana>
  );
}
