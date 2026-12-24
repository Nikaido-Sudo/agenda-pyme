import { useId, useState, type InputHTMLAttributes, type ReactNode } from 'react';

interface Props extends Omit<InputHTMLAttributes<HTMLInputElement>, 'id' | 'onChange' | 'value'> {
  etiqueta: string;
  valor: string;
  alCambiar: (valor: string) => void;
  error?: string | undefined;
  ayuda?: ReactNode;
}

/** Campo de formulario con su etiqueta, ayuda y error. Los de contraseña permiten ver lo escrito. */
export function Campo({ etiqueta, valor, alCambiar, error, ayuda, type = 'text', ...resto }: Props) {
  const id = useId();
  const [visible, setVisible] = useState(false);
  const esContrasena = type === 'password';
  const descripcion = [error && `${id}-error`, ayuda && `${id}-ayuda`].filter(Boolean).join(' ');

  return (
    <div className="campo">
      <label htmlFor={id}>{etiqueta}</label>
      <div className="campo-caja">
        <input
          {...resto}
          id={id}
          type={esContrasena && visible ? 'text' : type}
          value={valor}
          onChange={(e) => alCambiar(e.target.value)}
          aria-invalid={error ? true : undefined}
          aria-describedby={descripcion || undefined}
        />
        {esContrasena && (
          <button
            type="button"
            className="campo-ver"
            onClick={() => setVisible(!visible)}
            aria-label={`${visible ? 'Ocultar' : 'Mostrar'} ${etiqueta.toLowerCase()}`}
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" />
              <circle cx="12" cy="12" r="2.75" />
              {visible && <path d="m4 4 16 16" />}
            </svg>
          </button>
        )}
      </div>
      {error && (
        <p className="campo-error" id={`${id}-error`}>
          {error}
        </p>
      )}
      {ayuda && <div id={`${id}-ayuda`}>{ayuda}</div>}
    </div>
  );
}
