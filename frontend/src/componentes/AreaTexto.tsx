import { useId } from 'react';

interface Props {
  etiqueta: string;
  valor: string;
  alCambiar: (valor: string) => void;
  requerido?: boolean;
}

export function AreaTexto({ etiqueta, valor, alCambiar, requerido = false }: Props) {
  const id = useId();
  return (
    <div className="campo">
      <label htmlFor={id}>{etiqueta}</label>
      <textarea id={id} rows={2} maxLength={500} required={requerido} value={valor} onChange={(e) => alCambiar(e.target.value)} />
    </div>
  );
}
