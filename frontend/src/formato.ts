const HORA = new Intl.DateTimeFormat('es-CL', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' });
const DIA = new Intl.DateTimeFormat('es-CL', { weekday: 'long', day: 'numeric', month: 'long' });

/** Fecha local AAAA-MM-DD. toISOString daría la fecha en UTC, que de noche ya es mañana. */
export function fechaLocal(fecha: Date): string {
  const dos = (n: number) => String(n).padStart(2, '0');
  return `${fecha.getFullYear()}-${dos(fecha.getMonth() + 1)}-${dos(fecha.getDate())}`;
}

/** Fecha a mediodía: así sumar días nunca cae en la hora que falta o se repite al cambiar el horario de verano. */
export function desdeFechaLocal(texto: string | null): Date | null {
  const partes = /^(\d{4})-(\d{2})-(\d{2})$/.exec(texto ?? '');
  if (!partes) return null;
  const fecha = new Date(Number(partes[1]), Number(partes[2]) - 1, Number(partes[3]), 12);
  return fechaLocal(fecha) === texto ? fecha : null;
}

export function sumarDias(fecha: Date, dias: number): Date {
  const nueva = new Date(fecha);
  nueva.setDate(nueva.getDate() + dias);
  return nueva;
}

export function lunesDe(fecha: Date): Date {
  // getDay: 0 = domingo, que aquí cierra la semana.
  return sumarDias(fecha, -((fecha.getDay() + 6) % 7));
}

const DIA_CORTO = new Intl.DateTimeFormat('es-CL', { weekday: 'short' });
const MES = new Intl.DateTimeFormat('es-CL', { month: 'long' });

/** "lun", "mar"… */
export function diaCorto(fecha: Date): string {
  return DIA_CORTO.format(fecha).replace('.', '');
}

/** "21 al 27 de diciembre", o "28 de diciembre al 3 de enero" si cruza de mes. */
export function tituloSemana(lunes: Date): string {
  const domingo = sumarDias(lunes, 6);
  const inicio = lunes.getMonth() === domingo.getMonth() ? '' : ` de ${MES.format(lunes)}`;
  return `${lunes.getDate()}${inicio} al ${domingo.getDate()} de ${MES.format(domingo)}`;
}

export function hora(instante: string): string {
  return HORA.format(new Date(instante));
}

export function tituloDia(fecha: Date): string {
  const texto = DIA.format(fecha);
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}

const PRECIO = new Intl.NumberFormat('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 });

export function precio(pesos: number): string {
  return PRECIO.format(pesos);
}

const FECHA_CORTA = new Intl.DateTimeFormat('es-CL', { day: '2-digit', month: '2-digit', year: 'numeric' });

export function fechaCorta(instante: string): string {
  return FECHA_CORTA.format(new Date(instante));
}
