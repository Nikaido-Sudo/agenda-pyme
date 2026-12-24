import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, expect, test, vi } from 'vitest';
import { errorDelDia } from '../horario';
import { abrirCon, simular } from './servidor';

const MANANA = { diaSemana: 1, apertura: '09:00:00', cierre: '13:00:00' };
const TARDE = { diaSemana: 1, apertura: '15:00:00', cierre: '19:00:00' };
const dia = async (nombre: string) => within(await screen.findByRole('group', { name: nombre }));
const guardar = () => screen.getByRole('button', { name: 'Guardar horario' });

afterEach(() => vi.unstubAllGlobals());

test('el ADMIN abre un día, lo copia a la semana y la guarda completa', async () => {
  const pedidos = simular({
    'GET /horario': [{ cuerpo: { tramos: [] } }],
    'PUT /horario': [{ cuerpo: { tramos: [MANANA] } }],
  });
  abrirCon('ADMIN', '/horario');
  const lunes = await dia('Lunes');
  expect(screen.getByText(/se puede agendar a cualquier hora/)).toBeInTheDocument();
  expect(guardar()).toBeDisabled();

  await userEvent.click(lunes.getByRole('button', { name: 'Abrir este día' }));
  fireEvent.change(lunes.getByLabelText('Cierre del tramo 1'), { target: { value: '13:00' } });
  await userEvent.click(lunes.getByRole('button', { name: /Copiar/ }));
  await userEvent.click((await dia('Martes')).getByRole('button', { name: 'Quitar el tramo 1' }));
  await userEvent.click(guardar());

  expect(await screen.findByText('Horario guardado.')).toBeInTheDocument();
  expect(pedidos.at(-1)!.cuerpo).toEqual({
    tramos: [1, 3, 4, 5].map((diaSemana) => ({ diaSemana, apertura: '09:00', cierre: '13:00' })),
  });
});

test('indica en qué día se cruzan los tramos y no deja guardar', async () => {
  simular({ 'GET /horario': [{ cuerpo: { tramos: [MANANA, TARDE] } }] });
  abrirCon('ADMIN', '/horario');
  const lunes = await dia('Lunes');
  fireEvent.change(lunes.getByLabelText('Apertura del tramo 2'), { target: { value: '12:00' } });

  expect(lunes.getByRole('alert')).toHaveTextContent('se cruzan');
  expect(guardar()).toBeDisabled();
  fireEvent.change(lunes.getByLabelText('Apertura del tramo 2'), { target: { value: '13:00' } });
  await waitFor(() => expect(guardar()).toBeEnabled());
});

test('el empleado lo ve, pero no puede cambiarlo', async () => {
  simular({ 'GET /horario': [{ cuerpo: { tramos: [MANANA, TARDE] } }] });
  abrirCon('EMPLEADO', '/horario');

  expect(await screen.findByText('09:00 a 13:00, 15:00 a 19:00')).toBeInTheDocument();
  expect(screen.getAllByText('Cerrado')).toHaveLength(6);
  expect(screen.queryByRole('button', { name: /Guardar|Abrir|Agregar/ })).not.toBeInTheDocument();
});

test('aplica las mismas reglas que el backend', () => {
  const t = (apertura: string, cierre: string) => ({ apertura, cierre });
  expect(errorDelDia([])).toBeNull();
  expect(errorDelDia([t('13:00', '19:00'), t('09:00', '13:00')])).toBeNull();
  expect(errorDelDia([t('09:00', '09:00')])).toMatch(/antes/);
  expect(errorDelDia([t('12:59', '19:00'), t('09:00', '13:00')])).toMatch(/cruzan/);
});
