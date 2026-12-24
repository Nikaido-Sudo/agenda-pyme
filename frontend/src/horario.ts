import type { Tramo } from './api/cliente';

/** En el orden del backend: 1 = lunes, 7 = domingo. */
export const DIAS = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];

export type TramoDia = Pick<Tramo, 'apertura' | 'cierre'>;
/** Siete listas, de lunes a domingo. Un día sin tramos está cerrado. */
export type Semana = TramoDia[][];

export function aSemana(tramos: Tramo[]): Semana {
  // El backend entrega "09:00:00" y los campos de hora usan "09:00".
  return DIAS.map((_, i) =>
    tramos
      .filter((t) => t.diaSemana === i + 1)
      .map((t) => ({ apertura: t.apertura.slice(0, 5), cierre: t.cierre.slice(0, 5) })),
  );
}

export function aTramos(semana: Semana): Tramo[] {
  return semana.flatMap((dia, i) => dia.map((t) => ({ diaSemana: i + 1, ...t })));
}

/** Motivo por el que un día no se puede guardar. Mismas reglas que el backend, que las revisa igual. */
export function errorDelDia(dia: TramoDia[]): string | null {
  // "HH:mm" se ordena igual como texto que como hora.
  const completos = dia.filter((t) => t.apertura && t.cierre);
  if (completos.some((t) => t.apertura >= t.cierre)) return 'La apertura debe ser antes del cierre.';
  const ordenados = [...completos].sort((a, b) => a.apertura.localeCompare(b.apertura));
  if (ordenados.some((t, i) => i > 0 && t.apertura < ordenados[i - 1]!.cierre)) return 'Hay tramos que se cruzan.';
  return null;
}
