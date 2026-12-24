import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import type { Reserva } from '../api/cliente';
import { desdeFechaLocal, fechaLocal, lunesDe, sumarDias, tituloSemana } from '../formato';
import { abrirCon, simular, type Pedido, type Servidor } from './servidor';

const RESERVA: Reserva = {
  id: 'r1', clienteId: 'c1', clienteNombre: 'Carla Soto', servicioId: 's1', servicioNombre: 'Corte',
  profesionalId: 'p1', profesionalNombre: 'Luis', inicio: new Date('2099-03-10T10:00').toISOString(),
  fin: new Date('2099-03-10T10:45').toISOString(), precioClp: 15000, estado: 'AGENDADA', notas: null, version: 4,
};
let servidor: Servidor;
let pedidos: Pedido[];

beforeEach(() => {
  servidor = {
    'GET /reservas': [{ cuerpo: [RESERVA] }],
    'GET /servicios': [{ cuerpo: [{ id: 's1', nombre: 'Corte', duracionMinutos: 45, precioClp: 15000 }] }],
    'GET /profesionales': [{ cuerpo: [{ id: 'p0', nombre: 'Ana', propio: true }, { id: 'p1', nombre: 'Luis', propio: false }] }],
    'GET /clientes': [{ cuerpo: [{ id: 'c1', nombre: 'Carla Soto', rut: null, telefono: null }] }],
  };
  pedidos = simular(servidor);
  abrirCon('ADMIN', '/?dia=2099-03-10');
});
afterEach(() => vi.unstubAllGlobals());

const enviados = (clave: string) => pedidos.filter((p) => p.clave === clave);
const boton = (name: string | RegExp) => screen.getByRole('button', { name });

async function llenarNueva(hora = '11:30') {
  await userEvent.click(boton('Nueva reserva'));
  await userEvent.type(await screen.findByLabelText('Cliente'), 'carla');
  const ventana = within(screen.getByRole('dialog'));
  await userEvent.click(await ventana.findByRole('button', { name: /Carla Soto/ }));
  await userEvent.click(screen.getByRole('combobox', { name: 'Servicio' }));
  await userEvent.click(screen.getByRole('option', { name: /^Corte/ }));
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

test('la semana pide de lunes a domingo, avanza de a siete días y abre un día', async () => {
  await screen.findByText('Carla Soto');
  await userEvent.click(boton('Semana'));

  expect(await screen.findByRole('heading', { name: '9 al 15 de marzo' })).toBeInTheDocument();
  await waitFor(() => expect(enviados('GET /reservas').at(-1)!.ruta).toBe('/reservas?desde=2099-03-09&hasta=2099-03-15'));
  expect(await screen.findByRole('button', { name: /Carla Soto/ })).toBeInTheDocument();
  expect(screen.getAllByText('Sin reservas')).toHaveLength(6);

  await userEvent.click(boton('Semana siguiente'));
  await waitFor(() => expect(enviados('GET /reservas').at(-1)!.ruta).toBe('/reservas?desde=2099-03-16&hasta=2099-03-22'));
  await userEvent.click(await screen.findByRole('button', { name: /^Ver viernes, 20 de marzo/ }));
  expect(await screen.findByRole('heading', { name: /^Viernes, 20 de marzo/ })).toBeInTheDocument();
});

test('filtra por profesional y muestra lo recién agendado aunque sea de otra persona', async () => {
  servidor['GET /reservas'] = [{ cuerpo: [RESERVA, { ...RESERVA, id: 'r2', clienteNombre: 'Bruno', profesionalId: 'p9', profesionalNombre: 'Exempleada' }] }];
  servidor['POST /reservas'] = [{ estado: 201, cuerpo: RESERVA }];
  await userEvent.click(boton('Día siguiente'));
  await userEvent.click(boton('Día anterior'));
  await screen.findByText('Bruno');
  const filtro = screen.getByRole('combobox', { name: 'Filtrar por profesional' });
  // Quien ya no está activo aparece solo porque tiene reservas ese día.
  await userEvent.click(filtro);
  await userEvent.click(screen.getByRole('option', { name: 'Exempleada' }));
  expect(screen.queryByText('Carla Soto')).not.toBeInTheDocument();
  expect(screen.getByText('1 reserva')).toBeInTheDocument();

  await llenarNueva();
  await userEvent.click(boton('Agendar'));
  await waitFor(() => expect(filtro).toHaveTextContent('Todo el equipo'));
  expect(await screen.findByText('Carla Soto')).toBeInTheDocument();
});

test('la semana parte el lunes, también si es domingo o cruza de mes', () => {
  const lunes = lunesDe(desdeFechaLocal('2027-01-03')!);
  expect(fechaLocal(lunes)).toBe('2026-12-28');
  expect(fechaLocal(lunesDe(lunes))).toBe('2026-12-28');
  expect(tituloSemana(lunes)).toBe('28 de diciembre al 3 de enero');
});

test('las listas se manejan con el teclado y Escape no cierra la ventana', async () => {
  await userEvent.click(boton('Nueva reserva'));
  const servicio = await screen.findByRole('combobox', { name: 'Servicio' });
  servicio.focus();
  await userEvent.keyboard('{ArrowDown}');
  expect(screen.getByRole('listbox')).toBeInTheDocument();
  await userEvent.keyboard('{Escape}');
  expect(screen.queryByRole('listbox')).not.toBeInTheDocument();
  expect(screen.getByRole('dialog')).toBeInTheDocument();

  await userEvent.keyboard('{ArrowDown}{Enter}');
  expect(servicio).toHaveTextContent(/^Corte/);
  await userEvent.click(servicio);
  await userEvent.click(screen.getByLabelText('Hora'));
  expect(screen.queryByRole('listbox')).not.toBeInTheDocument();
});
