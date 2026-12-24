/** Código de la empresa con la que se ingresó en este equipo. No es secreto: también va en su enlace. */
const CLAVE = 'agenda.empresa';

export const normalizarEmpresa = (codigo: string) => codigo.trim().toLowerCase();
export const recordarEmpresa = (codigo: string) => localStorage.setItem(CLAVE, codigo);
export const empresaRecordada = () => localStorage.getItem(CLAVE);
export const olvidarEmpresa = () => localStorage.removeItem(CLAVE);
export const enlaceDeIngreso = (codigo: string) => `${window.location.origin}/ingresar/${codigo}`;
