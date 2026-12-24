import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, expect, test, vi } from 'vitest';
import { abrirCon, simular } from './servidor';

const LUIS = { id: 'e1', nombre: 'Luis Vera', usuario: 'luis.vera', email: null, activo: true, debeCambiarContrasena: false };
const CLAVE = 'Clave-de-prueba';
const boton = (name: string | RegExp) => screen.getByRole('button', { name });

afterEach(() => vi.unstubAllGlobals());

test('crea un empleado solo con una contraseña segura', async () => {
  const pedidos = simular({
    'GET /empleados': [{ cuerpo: [] }, { cuerpo: [{ ...LUIS, debeCambiarContrasena: true }] }],
    'POST /empleados': [{ estado: 201, cuerpo: LUIS }],
  });
  abrirCon('ADMIN', '/empleados');
  await screen.findByText(/Aún no hay empleados/);
  await userEvent.click(boton('Nuevo empleado'));
  expect(screen.getByText(/\/ingresar\/estudio-ana$/)).toBeInTheDocument();
  await userEvent.type(screen.getByLabelText('Nombre'), 'Luis Vera');
  await userEvent.type(screen.getByLabelText('Usuario'), 'luis.vera');
  await userEvent.type(screen.getByLabelText('Contraseña inicial'), 'corta');
  expect(boton('Crear empleado')).toBeDisabled();
  await userEvent.clear(screen.getByLabelText('Contraseña inicial'));
  await userEvent.type(screen.getByLabelText('Contraseña inicial'), CLAVE);
  await userEvent.click(boton('Crear empleado'));

  expect(await screen.findByText(/Empleado creado/)).toBeInTheDocument();
  expect(await screen.findByRole('button', { name: /Luis Vera.*Contraseña inicial/ })).toBeInTheDocument();
  expect(pedidos.find((p) => p.clave === 'POST /empleados')!.cuerpo).toEqual({ nombre: 'Luis Vera', usuario: 'luis.vera', email: '', contrasenaInicial: CLAVE });
});

test('un usuario ya usado se explica sin perder lo escrito', async () => {
  simular({
    'GET /empleados': [{ cuerpo: [] }],
    'POST /empleados': [{ estado: 409, cuerpo: { detail: 'Ya existe una cuenta con ese nombre de usuario' } }],
  });
  abrirCon('ADMIN', '/empleados');
  await userEvent.click(boton('Nuevo empleado'));
  await userEvent.type(screen.getByLabelText('Nombre'), 'Luis');
  await userEvent.type(screen.getByLabelText('Usuario'), 'luis.vera');
  await userEvent.type(screen.getByLabelText('Contraseña inicial'), CLAVE);
  await userEvent.click(boton('Crear empleado'));

  expect(await screen.findByRole('alert')).toHaveTextContent('Ya existe una cuenta con ese nombre de usuario');
  expect(screen.getByLabelText('Nombre')).toHaveValue('Luis');
});

test('desactivar pide confirmación y se puede volver a activar', async () => {
  const pedidos = simular({
    'GET /empleados': [{ cuerpo: [LUIS] }, { cuerpo: [{ ...LUIS, activo: false }] }, { cuerpo: [LUIS] }],
    'POST /empleados/e1/desactivar': [{ estado: 204 }],
    'POST /empleados/e1/activar': [{ estado: 204 }],
  });
  abrirCon('ADMIN', '/empleados');
  await userEvent.click(await screen.findByRole('button', { name: /Luis Vera/ }));
  await userEvent.click(boton('Desactivar empleado'));
  expect(pedidos).toHaveLength(1);
  await userEvent.click(boton('Sí, desactivar'));

  await userEvent.click(await screen.findByRole('button', { name: /Luis Vera.*Inactivo/ }));
  await userEvent.click(boton('Activar empleado'));
  await waitFor(() => expect(pedidos.map((p) => p.clave)).toContain('POST /empleados/e1/activar'));
  expect(await screen.findByText('Luis Vera puede ingresar de nuevo.')).toBeInTheDocument();
});

test('asigna otra contraseña inicial', async () => {
  const pedidos = simular({
    'GET /empleados': [{ cuerpo: [LUIS] }],
    'POST /empleados/e1/restablecer-contrasena': [{ estado: 204 }],
  });
  abrirCon('ADMIN', '/empleados');
  await userEvent.click(await screen.findByRole('button', { name: /Luis Vera/ }));
  await userEvent.click(boton('Asignar otra contraseña'));
  await userEvent.type(screen.getByLabelText('Contraseña inicial'), CLAVE);
  await userEvent.click(boton('Asignar contraseña'));

  expect(await screen.findByText(/tiene una nueva contraseña inicial/)).toBeInTheDocument();
  expect(pedidos.find((p) => p.clave.endsWith('restablecer-contrasena'))!.cuerpo).toEqual({ contrasenaInicial: CLAVE });
});

test('el empleado no ve el enlace ni llega a la pantalla', async () => {
  const pedidos = simular({ 'GET /reservas': [{ cuerpo: [] }], 'GET /profesionales': [{ cuerpo: [] }] });
  abrirCon('EMPLEADO', '/empleados');

  await screen.findByText('No hay reservas para hoy.');
  expect(screen.queryByRole('link', { name: 'Empleados' })).not.toBeInTheDocument();
  expect(pedidos.map((p) => p.clave)).not.toContain('GET /empleados');
});
