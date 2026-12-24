const HORA = new Intl.DateTimeFormat('es-CL', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' });
const DIA = new Intl.DateTimeFormat('es-CL', { weekday: 'long', day: 'numeric', month: 'long' });

/** Fecha local AAAA-MM-DD. toISOString daría la fecha en UTC, que de noche ya es mañana. */
export function fechaLocal(fecha: Date): string {
  const dos = (n: number) => String(n).padStart(2, '0');
  return `${fecha.getFullYear()}-${dos(fecha.getMonth() + 1)}-${dos(fecha.getDate())}`;
}

export function hora(instante: string): string {
  return HORA.format(new Date(instante));
}

export function tituloDia(fecha: Date): string {
  const texto = DIA.format(fecha);
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}
