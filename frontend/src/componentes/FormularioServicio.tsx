import { useState } from 'react';
import { api, type Servicio } from '../api/cliente';
import { precio } from '../formato';
import { Campo } from './Campo';
import { useEnvio } from './useEnvio';
import { Ventana } from './Ventana';

interface Props {
  /** Al editar. Sin él, crea un servicio nuevo. */
  servicio?: Servicio | undefined;
  alGuardar: () => void;
  alCerrar: () => void;
}

export function FormularioServicio({ servicio, alGuardar, alCerrar }: Props) {
  const [nombre, setNombre] = useState(servicio?.nombre ?? '');
  const [duracion, setDuracion] = useState(servicio ? String(servicio.duracionMinutos) : '');
  // Solo dígitos: un campo numérico leería "15.000" como 15.
  const [pesos, setPesos] = useState(servicio ? String(servicio.precioClp) : '');

  const guardado = useEnvio(async () => {
    const datos = { nombre, duracionMinutos: Number(duracion), precioClp: Number(pesos) };
    await (servicio ? api.modificarServicio(servicio.id, datos) : api.crearServicio(datos));
    alGuardar();
  });
  const estado = useEnvio(async () => {
    if (!servicio) return;
    await (servicio.activo ? api.desactivarServicio(servicio.id) : api.activarServicio(servicio.id));
    alGuardar();
  });
  const ocupado = guardado.enviando || estado.enviando;
  const mensaje = guardado.mensaje ?? estado.mensaje;

  return (
    <Ventana titulo={servicio ? 'Editar servicio' : 'Nuevo servicio'} alCerrar={alCerrar}>
      <form onSubmit={guardado.enviar}>
        <Campo etiqueta="Nombre" required maxLength={120} autoComplete="off" valor={nombre} alCambiar={setNombre} error={guardado.errores.nombre} />
        <div className="dos">
          <Campo
            etiqueta="Duración (minutos)"
            type="number"
            inputMode="numeric"
            required
            min={5}
            max={480}
            valor={duracion}
            alCambiar={setDuracion}
            error={guardado.errores.duracionMinutos}
          />
          <Campo
            etiqueta="Precio en pesos"
            inputMode="numeric"
            required
            autoComplete="off"
            valor={pesos}
            alCambiar={(v) => setPesos(v.replace(/\D/g, '').slice(0, 9))}
            error={guardado.errores.precioClp}
            ayuda={pesos && <span className="tenue">{precio(Number(pesos))}</span>}
          />
        </div>
        {servicio && <p className="tenue">Las reservas ya agendadas conservan su duración y su precio.</p>}
        {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
        <button className="boton" disabled={ocupado}>
          {guardado.enviando ? 'Guardando…' : servicio ? 'Guardar cambios' : 'Crear servicio'}
        </button>
      </form>
      {servicio && (
        <form className="acciones" onSubmit={estado.enviar}>
          <button className="boton suave" disabled={ocupado}>{servicio.activo ? 'Desactivar servicio' : 'Activar servicio'}</button>
          {servicio.activo && <p className="tenue">Al desactivarlo no se puede agendar, pero no se borra.</p>}
        </form>
      )}
    </Ventana>
  );
}
