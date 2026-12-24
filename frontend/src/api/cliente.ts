/** Único lugar que habla con el backend. */

export type Rol = 'ADMIN' | 'EMPLEADO';

export interface Sesion {
  token: string;
  expiraEn: string;
  /** Código de la empresa, el de su enlace. */
  empresa: string;
  /** Nombre de la empresa. */
  negocio: string;
  nombre: string;
  rol: Rol;
  debeCambiarContrasena: boolean;
}

export interface Reserva {
  id: string;
  clienteId: string;
  clienteNombre: string;
  servicioId: string;
  servicioNombre: string;
  profesionalId: string;
  profesionalNombre: string;
  inicio: string;
  fin: string;
  precioClp: number;
  estado: 'AGENDADA' | 'COMPLETADA' | 'CANCELADA' | 'NO_ASISTIO';
  notas: string | null;
  version: number;
}

/** Una acción sobre una reserva y cómo quedó después de ella. */
export interface RegistroBitacora {
  accion: 'CREAR' | 'MODIFICAR' | 'CANCELAR' | 'COMPLETAR' | 'NO_ASISTIO';
  fecha: string;
  usuarioNombre: string;
  motivo: string | null;
  fueraDeHorario: boolean;
  clienteNombre: string;
  servicioNombre: string;
  profesionalNombre: string;
  inicio: string;
  fin: string;
  precioClp: number;
}

export interface Cliente {
  id: string;
  nombre: string;
  rut: string | null;
  telefono: string | null;
  email: string | null;
  notas: string | null;
}

export interface ClienteEliminado {
  id: string;
  nombre: string;
  rut: string | null;
  eliminadoEn: string;
}

export interface ClienteDatos {
  nombre: string;
  rut?: string;
  telefono?: string;
  email?: string;
  notas?: string;
}

export interface Servicio {
  id: string;
  nombre: string;
  duracionMinutos: number;
  precioClp: number;
  activo: boolean;
}

export type ServicioDatos = Pick<Servicio, 'nombre' | 'duracionMinutos' | 'precioClp'>;

export interface Profesional {
  id: string;
  nombre: string;
  /** Es la persona conectada. */
  propio: boolean;
}

export interface Empleado {
  id: string;
  nombre: string;
  usuario: string;
  email: string | null;
  activo: boolean;
  /** Todavía usa la contraseña que le asignó el ADMIN. */
  debeCambiarContrasena: boolean;
}

export interface ReservaDatos {
  clienteId: string;
  servicioId: string;
  profesionalId: string;
  inicio: string;
  notas: string;
  confirmarFueraDeHorario?: boolean;
  motivo?: string;
  /** Obligatoria al modificar: permite detectar que otra persona la cambió antes. */
  version?: number;
}

/** Día: 1 = lunes, 7 = domingo. Horas "HH:mm". */
export interface Tramo {
  diaSemana: number;
  apertura: string;
  cierre: string;
}

export type Cierre = 'cancelar' | 'completar' | 'no-asistio';

/** Error listo para mostrar. `errores` trae el motivo por cada campo inválido y `codigo`, la regla de negocio. */
export class ErrorApi extends Error {
  readonly estado: number;
  readonly codigo: string | undefined;
  readonly errores: Record<string, string>;

  constructor(estado: number, mensaje: string, codigo?: string, errores: Record<string, string> = {}) {
    super(mensaje);
    this.estado = estado;
    this.codigo = codigo;
    this.errores = errores;
  }
}

let token: string | null = null;
let alTerminarSesion: () => void = () => {};

export function usarToken(nuevo: string | null) {
  token = nuevo;
}

/** Registra qué hacer cuando el backend rechaza el token (vencido, usuario desactivado o contraseña cambiada). */
export function avisarFinDeSesion(accion: () => void) {
  alTerminarSesion = accion;
}

interface Opciones {
  metodo?: 'GET' | 'POST' | 'PUT';
  cuerpo?: unknown;
  /** Sin token: inicio de sesión. */
  publico?: boolean;
}

async function pedir<T>(ruta: string, { metodo = 'GET', cuerpo, publico = false }: Opciones = {}): Promise<T> {
  const encabezados: Record<string, string> = {};
  if (cuerpo !== undefined) encabezados['Content-Type'] = 'application/json';
  if (token && !publico) encabezados['Authorization'] = `Bearer ${token}`;

  let respuesta: Response;
  try {
    respuesta = await fetch(`/api${ruta}`, {
      method: metodo,
      headers: encabezados,
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
    });
  } catch {
    throw new ErrorApi(0, 'No hay conexión con el servidor. Revisa tu internet e inténtalo de nuevo.');
  }

  if (respuesta.ok) {
    const texto = await respuesta.text();
    return (texto ? JSON.parse(texto) : undefined) as T;
  }
  // Spring agrega este encabezado cuando rechaza el token, no cuando la contraseña es incorrecta.
  if (respuesta.status === 401 && respuesta.headers.has('WWW-Authenticate')) {
    alTerminarSesion();
    throw new ErrorApi(401, 'Tu sesión terminó. Vuelve a ingresar.');
  }
  if (respuesta.status >= 500) {
    throw new ErrorApi(respuesta.status, 'El servidor no está disponible. Inténtalo de nuevo en un momento.');
  }
  const problema = (await respuesta.json().catch(() => ({}))) as {
    detail?: string;
    codigo?: string;
    errores?: Record<string, string>;
  };
  const mensaje = respuesta.status === 403 ? 'No tienes permiso para hacer esto.' : problema.detail;
  throw new ErrorApi(respuesta.status, mensaje ?? 'No se pudo completar la acción.', problema.codigo, problema.errores);
}

export function pareceRut(texto: string): boolean {
  return /^\d{7,8}[\dk]$/i.test(texto.replace(/[.\-\s]/g, ''));
}

export const api = {
  ingresar: (empresa: string, usuario: string, contrasena: string) =>
    pedir<Sesion>('/auth/login', { metodo: 'POST', cuerpo: { empresa, usuario, contrasena }, publico: true }),
  cambiarContrasena: (actual: string, nueva: string) =>
    pedir<Sesion>('/auth/cambiar-contrasena', { metodo: 'POST', cuerpo: { actual, nueva } }),
  /** Fechas AAAA-MM-DD, ambas incluidas. */
  reservas: (desde: string, hasta: string) =>
    pedir<Reserva[]>(`/reservas?${new URLSearchParams({ desde, hasta })}`),
  crearReserva: (datos: ReservaDatos) => pedir<Reserva>('/reservas', { metodo: 'POST', cuerpo: datos }),
  modificarReserva: (id: string, datos: ReservaDatos) =>
    pedir<Reserva>(`/reservas/${id}`, { metodo: 'PUT', cuerpo: datos }),
  cerrarReserva: (id: string, accion: Cierre) => pedir<Reserva>(`/reservas/${id}/${accion}`, { metodo: 'POST' }),
  /** Exige ser ADMIN. */
  bitacora: (id: string) => pedir<RegistroBitacora[]>(`/reservas/${id}/bitacora`),
  horario: () => pedir<{ tramos: Tramo[] }>('/horario'),
  /** Reemplaza la semana completa. Exige ser ADMIN. */
  guardarHorario: (tramos: Tramo[]) => pedir<{ tramos: Tramo[] }>('/horario', { metodo: 'PUT', cuerpo: { tramos } }),
  profesionales: () => pedir<Profesional[]>('/profesionales'),
  /** Todo lo de empleados exige ser ADMIN. */
  empleados: () => pedir<Empleado[]>('/empleados'),
  crearEmpleado: (datos: { nombre: string; usuario: string; email: string; contrasenaInicial: string }) =>
    pedir<Empleado>('/empleados', { metodo: 'POST', cuerpo: datos }),
  activarEmpleado: (id: string) => pedir<void>(`/empleados/${id}/activar`, { metodo: 'POST' }),
  /** También le cierra las sesiones, igual que restablecer su contraseña. */
  desactivarEmpleado: (id: string) => pedir<void>(`/empleados/${id}/desactivar`, { metodo: 'POST' }),
  restablecerContrasena: (id: string, contrasenaInicial: string) =>
    pedir<void>(`/empleados/${id}/restablecer-contrasena`, { metodo: 'POST', cuerpo: { contrasenaInicial } }),
  serviciosActivos: () => pedir<Servicio[]>('/servicios?soloActivos=true'),
  /** Incluye los inactivos. Crear, modificar, activar y desactivar exigen ser ADMIN. */
  servicios: () => pedir<Servicio[]>('/servicios'),
  crearServicio: (datos: ServicioDatos) => pedir<Servicio>('/servicios', { metodo: 'POST', cuerpo: datos }),
  modificarServicio: (id: string, datos: ServicioDatos) =>
    pedir<Servicio>(`/servicios/${id}`, { metodo: 'PUT', cuerpo: datos }),
  activarServicio: (id: string) => pedir<void>(`/servicios/${id}/activar`, { metodo: 'POST' }),
  desactivarServicio: (id: string) => pedir<void>(`/servicios/${id}/desactivar`, { metodo: 'POST' }),
  crearCliente: (datos: ClienteDatos) => pedir<Cliente>('/clientes', { metodo: 'POST', cuerpo: datos }),
  modificarCliente: (id: string, datos: ClienteDatos) =>
    pedir<Cliente>(`/clientes/${id}`, { metodo: 'PUT', cuerpo: datos }),
  /** Eliminado lógico. Eliminar, ver eliminados y restaurar exigen ser ADMIN. */
  eliminarCliente: (id: string) => pedir<void>(`/clientes/${id}/eliminar`, { metodo: 'POST' }),
  clientesEliminados: () => pedir<ClienteEliminado[]>('/clientes/eliminados'),
  restaurarCliente: (id: string) => pedir<void>(`/clientes/${id}/restaurar`, { metodo: 'POST' }),
  clientes: () => pedir<Cliente[]>('/clientes'),
  /** Por nombre, o por RUT si el texto parece uno. El RUT va en el cuerpo: es un dato personal y las URL se registran. */
  buscarClientes: async (texto: string): Promise<Cliente[]> => {
    if (!pareceRut(texto)) return pedir<Cliente[]>(`/clientes?${new URLSearchParams({ nombre: texto })}`);
    try {
      return [await pedir<Cliente>('/clientes/buscar-por-rut', { metodo: 'POST', cuerpo: { rut: texto } })];
    } catch (e) {
      if (e instanceof ErrorApi && (e.estado === 404 || e.estado === 400)) return [];
      throw e;
    }
  },
};
