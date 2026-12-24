import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, expect, test, vi } from 'vitest';
import { abrirCon, simular } from './servidor';

const CARLA = { id: 'c1', nombre: 'Carla Soto', rut: '12345678-5', telefono: '+56 9 1111 2222', email: 'carla@example.com', notas: 'Alergia al látex' };
const BRUNO = { id: 'c2', nombre: 'Bruno Díaz', rut: null, telefono: null, email: null, notas: null };
const boton = (name: string | RegExp) => screen.getByRole('button', { name });
const cerrada = () => waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());

afterEach(() => vi.unstubAllGlobals());

test('el empleado también puede crear clientes', async () => {
  const pedidos = simular({
    'GET /clientes': [{ cuerpo: [] }, { cuerpo: [BRUNO] }],
    'POST /clientes': [{ estado: 201, cuerpo: BRUNO }],
  });
  abrirCon('EMPLEADO', '/clientes');
  await screen.findByText('Aún no hay clientes.');
  await userEvent.click(boton('Nuevo cliente'));
  await userEvent.type(screen.getByLabelText('Nombre'), 'Bruno Díaz');
  await userEvent.click(boton('Crear cliente'));

  await cerrada();
  expect(await screen.findByText('Bruno Díaz')).toBeInTheDocument();
  expect(pedidos.find((p) => p.clave === 'POST /clientes')!.cuerpo).toMatchObject({ nombre: 'Bruno Díaz', rut: '' });
});

test('editar un dato conserva los demás', async () => {
  const pedidos = simular({ 'GET /clientes': [{ cuerpo: [CARLA] }], 'PUT /clientes/c1': [{ cuerpo: CARLA }] });
  abrirCon('EMPLEADO', '/clientes');
  await userEvent.click(await screen.findByRole('button', { name: /Carla Soto/ }));
  await userEvent.clear(screen.getByLabelText('Teléfono (opcional)'));
  await userEvent.type(screen.getByLabelText('Teléfono (opcional)'), '22 333');
  await userEvent.click(boton('Guardar cambios'));

  await cerrada();
  const { id: _, ...datos } = CARLA;
  expect(pedidos.find((p) => p.clave === 'PUT /clientes/c1')!.cuerpo).toEqual({ ...datos, telefono: '22 333' });
});

test('busca por nombre en la URL, pero el RUT solo viaja en el cuerpo', async () => {
  const pedidos = simular({
    'GET /clientes': [{ cuerpo: [CARLA, BRUNO] }, { cuerpo: [BRUNO] }],
    'POST /clientes/buscar-por-rut': [{ cuerpo: CARLA }, { estado: 404 }],
  });
  abrirCon('ADMIN', '/clientes');
  await screen.findByText('Carla Soto');
  const buscar = screen.getByLabelText('Buscar');

  await userEvent.type(buscar, 'bru');
  await waitFor(() => expect(screen.queryByText('Carla Soto')).not.toBeInTheDocument());
  expect(pedidos.at(-1)!.ruta).toBe('/clientes?nombre=bru');

  await userEvent.clear(buscar);
  await userEvent.paste('12.345.678-5');
  expect(await screen.findByText('Carla Soto')).toBeInTheDocument();
  await userEvent.clear(buscar);
  await userEvent.paste('11.111.111-1');
  expect(await screen.findByText('Ningún cliente coincide con la búsqueda.')).toBeInTheDocument();
  expect(pedidos.filter((p) => /\d{3}/.test(p.ruta))).toEqual([]);
});

test('muestra junto al campo por qué el RUT no sirve', async () => {
  simular({
    'GET /clientes': [{ cuerpo: [] }],
    'POST /clientes': [{ estado: 400, cuerpo: { detail: 'Hay datos inválidos', errores: { rut: 'El RUT no es válido' } } }],
  });
  abrirCon('ADMIN', '/clientes');
  await userEvent.click(boton('Nuevo cliente'));
  await userEvent.type(screen.getByLabelText('Nombre'), 'Ana');
  await userEvent.type(screen.getByLabelText('RUT (opcional)'), '1-1');
  await userEvent.click(boton('Crear cliente'));

  expect(await screen.findByText('El RUT no es válido')).toBeInTheDocument();
  expect(screen.getByLabelText('RUT (opcional)')).toBeInvalid();
});

test('eliminar exige confirmar y explica por qué no se puede', async () => {
  const pedidos = simular({
    'GET /clientes': [{ cuerpo: [CARLA] }, { cuerpo: [] }],
    'POST /clientes/c1/eliminar': [{ estado: 422, cuerpo: { codigo: 'CLIENTE_CON_RESERVAS', detail: 'Tiene una reserva agendada' } }, { estado: 204 }],
  });
  abrirCon('ADMIN', '/clientes');
  await userEvent.click(await screen.findByRole('button', { name: /Carla Soto/ }));
  await userEvent.click(boton('Eliminar cliente'));
  expect(pedidos.filter((p) => p.clave.endsWith('eliminar'))).toHaveLength(0);
  await userEvent.click(boton('Sí, eliminar'));
  expect(await screen.findByRole('alert')).toHaveTextContent('Tiene una reserva agendada');
  await userEvent.click(boton('Sí, eliminar'));

  await cerrada();
  expect(await screen.findByText('Aún no hay clientes.')).toBeInTheDocument();
});

test('el ADMIN restaura a un cliente eliminado', async () => {
  simular({
    'GET /clientes': [{ cuerpo: [] }, { cuerpo: [CARLA] }],
    'GET /clientes/eliminados': [{ cuerpo: [{ id: 'c1', nombre: 'Carla Soto', rut: null, eliminadoEn: '2026-12-24T15:00:00Z' }] }],
    'POST /clientes/c1/restaurar': [{ estado: 204 }],
  });
  abrirCon('ADMIN', '/clientes');
  await userEvent.click(boton('Ver clientes eliminados'));
  await userEvent.click(await screen.findByRole('button', { name: 'Restaurar a Carla Soto' }));

  expect(await screen.findByText('No hay clientes eliminados.')).toBeInTheDocument();
  expect(await screen.findByText('Carla Soto')).toBeInTheDocument();
});

test('el empleado no ve las opciones de eliminar ni restaurar', async () => {
  simular({ 'GET /clientes': [{ cuerpo: [CARLA] }] });
  abrirCon('EMPLEADO', '/clientes');
  await userEvent.click(await screen.findByRole('button', { name: /Carla Soto/ }));

  expect(boton('Guardar cambios')).toBeInTheDocument();
  expect(screen.queryByRole('button', { name: /elimina/i })).not.toBeInTheDocument();
});
