import { useState } from 'react';
import { Link, Navigate, useParams } from 'react-router';
import { api } from '../api/cliente';
import { Campo } from '../componentes/Campo';
import { MarcoAcceso } from '../componentes/MarcoAcceso';
import { useEnvio } from '../componentes/useEnvio';
import { empresaRecordada, normalizarEmpresa, olvidarEmpresa, recordarEmpresa } from '../sesion/empresa';
import { useSesion } from '../sesion/Sesion';

/**
 * Cada empresa entra por su enlace, /ingresar/<código>. La pantalla repite el código del enlace,
 * pero no confirma si existe ni muestra otras empresas.
 */
export function Ingresar() {
  const { iniciar, aviso } = useSesion();
  const delEnlace = normalizarEmpresa(useParams()['empresa'] ?? '');
  const [escrita, setEscrita] = useState('');
  const [usuario, setUsuario] = useState('');
  const [contrasena, setContrasena] = useState('');
  const { enviar, enviando, mensaje } = useEnvio(async () => {
    const sesion = await api.ingresar(delEnlace || normalizarEmpresa(escrita), usuario, contrasena);
    recordarEmpresa(sesion.empresa);
    iniciar(sesion);
  });

  const recordada = empresaRecordada();
  if (!delEnlace && recordada) return <Navigate to={`/ingresar/${encodeURIComponent(recordada)}`} replace />;

  return (
    <MarcoAcceso titulo="Ingresa a tu agenda">
      {delEnlace && <p className="acceso-intro">Empresa: <strong>{delEnlace}</strong></p>}
      <form onSubmit={enviar}>
        {aviso && !mensaje && <p className="aviso">{aviso}</p>}
        {mensaje && <p className="alerta" role="alert">{mensaje}</p>}
        {!delEnlace && (
          <Campo
            etiqueta="Empresa"
            autoComplete="organization"
            autoCapitalize="none"
            spellCheck={false}
            required
            maxLength={100}
            valor={escrita}
            alCambiar={setEscrita}
            ayuda={<span className="tenue">El código que te entregaron, por ejemplo mi-empresa.</span>}
          />
        )}
        <Campo
          etiqueta="Usuario"
          autoComplete="username"
          autoCapitalize="none"
          spellCheck={false}
          required
          maxLength={100}
          valor={usuario}
          alCambiar={setUsuario}
        />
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
      <p className="acceso-pie">Si olvidaste tu contraseña, pídele a tu administrador que te asigne otra.</p>
      {delEnlace && <p className="acceso-pie"><Link to="/ingresar" onClick={olvidarEmpresa}>No es mi empresa</Link></p>}
    </MarcoAcceso>
  );
}
