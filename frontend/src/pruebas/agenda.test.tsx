import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { App } from '../App';
import type { Reserva } from '../api/cliente';
import { desdeFechaLocal, fechaLocal, sumarDias } from '../formato';
import { ProveedorSesion } from '../sesion/Sesion';

const RESERVA: Reserva = {
  id: 'r1', clienteId: 'c1', clienteNombre: 'Carla Soto', servicioId: 's1', servicioNombre: 'Corte',
  profesionalId: 'p1', profesionalNombre: 'Luis', inicio: new Date('2099-03-10T10:00').toISOString(),
  fin: new Date('2099-03-10T10:45').toISOString(), precioClp: 15000, estado: 'AGENDADA', notas: null, version: 4,
};
type Respuesta = { estado?: number; cuerpo?: unknown };
let servidor: Record<string, Respuesta[]>;
let pedidos: { clave: string; ruta: string; cuerpo: Record<string, unknown> | undefined }[];

/** Cada clave "MÉTODO /ruta" responde en orden y repite la última respuesta. */
beforeEach(() => {
  pedidos = [];
  servidor = {
    'GET /reservas': [{ cuerpo: [RESERVA] }],
    'GET /servicios': [{ cuerpo: [{ id: 's1', nombre: 'Corte', duracionMinutos: 45, precioClp: 15000 }] }],
    'GET /profesionales': [{ cuerpo: [{ id: 'p0', nombre: 'Ana', propio: true }, { id: 'p1', nombre: 'Luis', propio: false }] }],
    'GET /clientes': [{ cuerpo: [{ id: 'c1', nombre: 'Carla Soto', rut: null, telefono: null }] }],
  };
  vi.stubGlobal('fetch', async (url: string, opciones: RequestInit) => {
    const ruta = url.replace('/api', '');
    const clave = `${opciones.method} ${ruta.split('?')[0]}`;
    pedidos.push({ clave, ruta, cuerpo: opciones.body ? JSON.parse(opciones.body as string) : undefined });
    const cola = servidor[clave];
    if (!cola) throw new Error(`sin respuesta para ${clave}`);
    const r = cola.length > 1 ? cola.shift()! : cola[0]!;
    return new Response(JSON.stringify(r.cuerpo ?? {}), { status: r.estado ?? 200 });
  });
  const expiraEn = new Date(Date.now() + 3_600_000).toISOString();
  sessionStorage.setItem('agenda.sesion', JSON.stringify({ token: 't', expiraEn, nombre: 'Ana', rol: 'ADMIN', debeCambiarContrasena: false }));
  render(
    <MemoryRouter initialEntries={['/?dia=2099-03-10']}>
      <ProveedorSesion><App /></ProveedorSesion>
    </MemoryRouter>,
  );
});
afterEach(() => vi.unstubAllGlobals());

const enviados = (clave: string) => pedidos.filter((p) => p.clave === clave);
const boton = (name: string | RegExp) => screen.getByRole('button', { name });

async function llenarNueva(hora = '11:30') {
  await userEvent.click(boton('Nueva reserva'));
  await userEvent.type(await screen.findByLabelText('Cliente'), 'carla');
  const ventana = within(screen.getByRole('dialog'));
  await userEvent.click(await ventana.findByRole('button', { name: /Carla Soto/ }));
  await userEvent.selectOptions(screen.getByLabelText('Servicio'), 's1');
  await userEvent.type(screen.getByLabelText('Hora'), hora);
}

test('se puede cambiar de día', async () => {
  await screen.findByText('Carla Soto');
  await userEvent.click(boton('Día siguiente'));

  expect(await screen.findByRole('heading', { name: /11 de marzo/ })).toBeInTheDocument();
  await waitFor(() => expect(enviados('GET /reservas').at(-1)!.ruta).toBe('/reservas?desde=2099-03-11&hasta=2099-03-11'));
});

test('agenda con el cliente encontrado y propone a quien está conectado', async () => {
  servidor['POST /reservas'] = [{ estado: 201, cuerpo: RESERVA }];
  await llenarNueva();
  await userEvent.click(boton('Agendar'));

  await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  expect(enviados('POST /reservas')[0]!.cuerpo).toEqual({
    clienteId: 'c1', servicioId: 's1', profesionalId: 'p0', notas: '', inicio: new Date('2099-03-10T11:30').toISOString(),
  });
  await waitFor(() => expect(enviados('GET /reservas')).toHaveLength(2));
});

test('fuera de horario pide confirmar, y la confirmación no sirve para otra hora', async () => {
  servidor['POST /reservas'] = [
    { estado: 422, cuerpo: { codigo: 'CONFIRMAR_FUERA_DE_HORARIO', detail: 'Está fuera del horario' } },
    { estado: 422, cuerpo: { codigo: 'CONFIRMAR_FUERA_DE_HORARIO', detail: 'Está fuera del horario' } },
    { estado: 201, cuerpo: RESERVA },
  ];
  await llenarNueva('22:00');
  await userEvent.click(boton('Agendar'));
  await userEvent.click(await screen.findByRole('checkbox'));
  await userEvent.clear(screen.getByLabelText('Hora'));
  await userEvent.type(screen.getByLabelText('Hora'), '23:00');
  expect(screen.queryByRole('checkbox')).not.toBeInTheDocument();
  await userEvent.click(boton('Agendar'));
  await userEvent.click(await screen.findByRole('checkbox'));
  await userEvent.click(boton('Agendar'));

  await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  expect(enviados('POST /reservas').map((p) => p.cuerpo!.confirmarFueraDeHorario)).toEqual([undefined, undefined, true]);
});

test('en el pasado pide el motivo', async () => {
  servidor['POST /reservas'] = [
    { estado: 422, cuerpo: { codigo: 'MOTIVO_REQUERIDO', detail: 'Escribe el motivo' } },
    { estado: 201, cuerpo: RESERVA },
  ];
  await llenarNueva();
  await userEvent.click(boton('Agendar'));
  await userEvent.type(await screen.findByLabelText('Motivo'), 'Llegó sin hora');
  await userEvent.click(boton('Agendar'));

  await waitFor(() => expect(enviados('POST /reservas')[1]?.cuerpo).toMatchObject({ motivo: 'Llegó sin hora' }));
});

test('el RUT se busca en el cuerpo, nunca en la URL, y sirve para crear el cliente', async () => {
  servidor['POST /clientes/buscar-por-rut'] = [{ estado: 404 }];
  servidor['POST /clientes'] = [{ estado: 201, cuerpo: { id: 'c9', nombre: 'Marta', rut: '12345678-5' } }];
  await userEvent.click(boton('Nueva reserva'));
  await userEvent.click(await screen.findByLabelText('Cliente'));
  await userEvent.paste('12.345.678-5');
  await userEvent.click(await screen.findByRole('button', { name: /Crear cliente nuevo/ }));
  expect(screen.getByLabelText('RUT (opcional)')).toHaveValue('12.345.678-5');
  await userEvent.type(screen.getByLabelText('Nombre del cliente'), 'Marta{Enter}');

  expect(await screen.findByText('Marta')).toBeInTheDocument();
  expect(enviados('POST /clientes')[0]!.cuerpo).toEqual({ nombre: 'Marta', rut: '12.345.678-5', telefono: '' });
  expect(enviados('POST /reservas')).toHaveLength(0);
  expect(pedidos.filter((p) => p.ruta.includes('345'))).toEqual([]);
});

test('modificar envía la versión y muestra el aviso si alguien la cambió antes', async () => {
  servidor['PUT /reservas/r1'] = [{ estado: 409, cuerpo: { detail: 'La reserva cambió mientras la editabas' } }];
  await userEvent.click(await screen.findByRole('button', { name: /Carla Soto/ }));
  await userEvent.click(boton('Modificar'));
  await userEvent.type(await screen.findByLabelText('Notas (opcional)'), 'Trae foto');
  await userEvent.click(boton('Guardar cambios'));

  expect(await screen.findByRole('alert')).toHaveTextContent('cambió mientras la editabas');
  expect(enviados('PUT /reservas/r1')[0]!.cuerpo).toMatchObject({ version: 4, notas: 'Trae foto', inicio: RESERVA.inicio, profesionalId: 'p1' });
});

test('cancelar exige confirmar, y antes de la hora no se puede completar', async () => {
  servidor['POST /reservas/r1/cancelar'] = [{ cuerpo: RESERVA }];
  await userEvent.click(await screen.findByRole('button', { name: /Carla Soto/ }));
  expect(screen.queryByRole('button', { name: 'Completada' })).not.toBeInTheDocument();
  await userEvent.click(boton('Cancelar reserva'));
  expect(enviados('POST /reservas/r1/cancelar')).toHaveLength(0);
  await userEvent.click(boton('Sí, cancelar reserva'));

  await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  expect(enviados('POST /reservas/r1/cancelar')).toHaveLength(1);
});

test('las fechas de la URL se validan y sumar días cruza meses', () => {
  for (const mala of [null, '', '2026-02-30', 'ayer']) expect(desdeFechaLocal(mala)).toBeNull();
  expect(fechaLocal(sumarDias(desdeFechaLocal('2026-12-31')!, 1))).toBe('2027-01-01');
});
