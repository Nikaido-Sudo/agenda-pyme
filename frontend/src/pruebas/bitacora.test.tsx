import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, expect, test, vi } from 'vitest';
import type { RegistroBitacora } from '../api/cliente';
import { abrirCon, simular } from './servidor';

const a = (hora: string) => new Date(`2099-03-10T${hora}`).toISOString();
const RESERVA = {
  id: 'r1', clienteId: 'c1', clienteNombre: 'Carla Soto', servicioId: 's1', servicioNombre: 'Corte', profesionalId: 'p1',
  profesionalNombre: 'Luis', inicio: a('16:00'), fin: a('16:45'), precioClp: 15000, estado: 'CANCELADA', notas: null, version: 2,
};
const CREADA: RegistroBitacora = {
  accion: 'CREAR', fecha: a('08:00'), usuarioNombre: 'Luis Vera', motivo: null, fueraDeHorario: false, clienteNombre: 'Carla Soto',
  servicioNombre: 'Corte', profesionalNombre: 'Luis', inicio: a('10:00'), fin: a('10:45'), precioClp: 15000,
};
const MOVIDA: RegistroBitacora = { ...CREADA, accion: 'MODIFICAR', usuarioNombre: 'Ana Rojas', motivo: 'Lo pidió', fueraDeHorario: true, inicio: a('16:00'), fin: a('16:45') };

async function abrir(rol: 'ADMIN' | 'EMPLEADO', bitacora: { estado?: number; cuerpo?: unknown }) {
  const pedidos = simular({ 'GET /reservas': [{ cuerpo: [RESERVA] }], 'GET /profesionales': [{ cuerpo: [] }], 'GET /reservas/r1/bitacora': [bitacora] });
  abrirCon(rol, '/?dia=2099-03-10');
  await userEvent.click(await screen.findByRole('button', { name: /Carla Soto/ }));
  return pedidos;
}

afterEach(() => vi.unstubAllGlobals());

test('el ADMIN ve quién hizo cada acción, qué cambió y por qué', async () => {
  const pedidos = await abrir('ADMIN', { cuerpo: [CREADA, MOVIDA, { ...MOVIDA, accion: 'MODIFICAR', motivo: null, fueraDeHorario: false }, { ...MOVIDA, accion: 'CANCELAR', motivo: null }] });
  // Solo se pide cuando alguien la abre.
  expect(pedidos.map((p) => p.clave)).not.toContain('GET /reservas/r1/bitacora');
  await userEvent.click(screen.getByRole('button', { name: 'Ver bitácora' }));

  const [creada, movida, igual, cancelada] = within(await screen.findByRole('list', { name: 'Bitácora' })).getAllByRole('listitem');
  expect(creada).toHaveTextContent('Luis Vera');
  expect(creada).toHaveTextContent('Servicio: Corte, $15.000');
  expect(movida).toHaveTextContent('Ana Rojas');
  expect(movida).toHaveTextContent('antes 10-03-2099, 10:00 a 10:45; ahora 10-03-2099, 16:00 a 16:45');
  expect(movida).not.toHaveTextContent('Servicio:');
  expect(movida).toHaveTextContent('Fuera del horario de atención');
  expect(movida).toHaveTextContent('Motivo: Lo pidió');
  expect(igual).toHaveTextContent('Sin cambios de hora');
  expect(cancelada).toHaveTextContent('Canceló la reserva');
});

test('explica si no se pudo cargar', async () => {
  await abrir('ADMIN', { estado: 404, cuerpo: { detail: 'Reserva no encontrada' } });
  await userEvent.click(screen.getByRole('button', { name: 'Ver bitácora' }));
  expect(await screen.findByRole('alert')).toHaveTextContent('Reserva no encontrada');
});

test('el empleado no ve la bitácora', async () => {
  await abrir('EMPLEADO', { cuerpo: [] });
  expect(screen.getByRole('dialog')).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: /bitácora/i })).not.toBeInTheDocument();
});
