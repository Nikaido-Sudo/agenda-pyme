import { render } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { vi } from 'vitest';
import { App } from '../App';
import type { Rol } from '../api/cliente';
import { ProveedorSesion } from '../sesion/Sesion';

/** Cada clave "MÉTODO /ruta" responde en orden y repite la última respuesta. */
export type Servidor = Record<string, { estado?: number; cuerpo?: unknown }[]>;
export interface Pedido {
  clave: string;
  ruta: string;
  cuerpo: Record<string, unknown> | undefined;
}

/** Reemplaza el backend y devuelve la lista, que se va llenando, de lo que pidió la pantalla. */
export function simular(servidor: Servidor): Pedido[] {
  const pedidos: Pedido[] = [];
  vi.stubGlobal('fetch', async (url: string, opciones: RequestInit) => {
    const ruta = url.replace('/api', '');
    const clave = `${opciones.method} ${ruta.split('?')[0]}`;
    pedidos.push({ clave, ruta, cuerpo: opciones.body ? JSON.parse(opciones.body as string) : undefined });
    const cola = servidor[clave];
    if (!cola) throw new Error(`sin respuesta para ${clave}`);
    const r = cola.length > 1 ? cola.shift()! : cola[0]!;
    return new Response(r.estado === 204 ? null : JSON.stringify(r.cuerpo ?? {}), { status: r.estado ?? 200 });
  });
  return pedidos;
}

export function abrirCon(rol: Rol, ruta: string) {
  const expiraEn = new Date(Date.now() + 3_600_000).toISOString();
  sessionStorage.setItem('agenda.sesion', JSON.stringify({ token: 't', expiraEn, empresa: 'estudio-ana', negocio: 'Estudio Ana', nombre: 'Ana', rol, debeCambiarContrasena: false }));
  render(
    <MemoryRouter initialEntries={[ruta]}>
      <ProveedorSesion><App /></ProveedorSesion>
    </MemoryRouter>,
  );
}
