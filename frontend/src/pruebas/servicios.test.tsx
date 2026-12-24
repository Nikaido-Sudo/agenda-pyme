import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, expect, test, vi } from 'vitest';
import { abrirCon, simular } from './servidor';

const CORTE = { id: 's1', nombre: 'Corte', duracionMinutos: 45, precioClp: 15000, activo: true };
const boton = (name: string | RegExp) => screen.getByRole('button', { name });
const cerrada = () => waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());

afterEach(() => vi.unstubAllGlobals());

test('el ADMIN crea un servicio y un precio con puntos no se confunde', async () => {
  const pedidos = simular({
    'GET /servicios': [{ cuerpo: [] }, { cuerpo: [CORTE] }],
    'POST /servicios': [{ estado: 201, cuerpo: CORTE }],
  });
  abrirCon('ADMIN', '/servicios');
  await screen.findByText(/Crea el primero/);
  await userEvent.click(boton('Nuevo servicio'));
  await userEvent.type(screen.getByLabelText('Nombre'), 'Corte');
  await userEvent.type(screen.getByLabelText('Duración (minutos)'), '45');
  await userEvent.click(screen.getByLabelText('Precio en pesos'));
  await userEvent.paste('$15.000');
  expect(screen.getByText('$15.000')).toBeInTheDocument();
  await userEvent.click(boton('Crear servicio'));

  await cerrada();
  expect(await screen.findByText('45 min')).toBeInTheDocument();
  expect(pedidos.find((p) => p.clave === 'POST /servicios')!.cuerpo).toEqual({ nombre: 'Corte', duracionMinutos: 45, precioClp: 15000 });
});

test('un nombre repetido se explica sin perder lo escrito', async () => {
  simular({
    'GET /servicios': [{ cuerpo: [CORTE] }],
    'PUT /servicios/s1': [{ estado: 409, cuerpo: { detail: 'Ya existe un servicio con ese nombre' } }],
  });
  abrirCon('ADMIN', '/servicios');
  await userEvent.click(await screen.findByRole('button', { name: /Corte/ }));
  await userEvent.type(screen.getByLabelText('Nombre'), ' y barba');
  await userEvent.click(boton('Guardar cambios'));

  expect(await screen.findByRole('alert')).toHaveTextContent('Ya existe un servicio con ese nombre');
  expect(screen.getByLabelText('Nombre')).toHaveValue('Corte y barba');
});

test('el ADMIN desactiva y vuelve a activar', async () => {
  const pedidos = simular({
    'GET /servicios': [{ cuerpo: [CORTE] }, { cuerpo: [{ ...CORTE, activo: false }] }],
    'POST /servicios/s1/desactivar': [{ estado: 204 }],
    'POST /servicios/s1/activar': [{ estado: 204 }],
  });
  abrirCon('ADMIN', '/servicios');
  await userEvent.click(await screen.findByRole('button', { name: /Corte/ }));
  await userEvent.click(boton('Desactivar servicio'));
  await screen.findByText('Inactivo');
  await userEvent.click(boton(/Corte/));
  await userEvent.click(boton('Activar servicio'));

  await cerrada();
  expect(pedidos.map((p) => p.clave)).toContain('POST /servicios/s1/activar');
});

test('el empleado solo ve los activos, sin opciones para cambiarlos', async () => {
  const pedidos = simular({ 'GET /servicios': [{ cuerpo: [CORTE] }] });
  abrirCon('EMPLEADO', '/servicios');

  expect(await screen.findByText('Corte')).toBeInTheDocument();
  expect(pedidos[0]!.ruta).toBe('/servicios?soloActivos=true');
  expect(screen.queryByRole('button', { name: /servicio|Corte/i })).not.toBeInTheDocument();
});

test.each([['ADMIN', true], ['EMPLEADO', false]] as const)('sin servicios, la reserva orienta al %s', async (rol, enlace) => {
  simular({ 'GET /reservas': [{ cuerpo: [] }], 'GET /servicios': [{ cuerpo: [] }], 'GET /profesionales': [{ cuerpo: [] }] });
  abrirCon(rol, '/');
  await userEvent.click(boton('Nueva reserva'));
  await screen.findByText(/hace falta al menos un servicio/);

  if (enlace) {
    await userEvent.click(screen.getByRole('link', { name: 'Ir a Servicios' }));
    expect(await screen.findByRole('heading', { name: 'Servicios' })).toBeInTheDocument();
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  } else {
    expect(screen.getByText(/Pídele al administrador/)).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Ir a Servicios' })).not.toBeInTheDocument();
  }
});
