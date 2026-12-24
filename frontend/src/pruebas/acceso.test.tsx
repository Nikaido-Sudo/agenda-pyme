import { act, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, test, vi } from 'vitest';
import { App } from '../App';
import type { Sesion } from '../api/cliente';
import { contrasenaSegura } from '../componentes/ReglasContrasena';
import { ProveedorSesion } from '../sesion/Sesion';

const enUnaHora = () => new Date(Date.now() + 3_600_000).toISOString();
const sesion = (extra: Partial<Sesion> = {}): Sesion => ({
  token: 'token-1',
  expiraEn: enUnaHora(),
  nombre: 'Ana',
  rol: 'ADMIN',
  debeCambiarContrasena: false,
  ...extra,
});

type Respuesta = { estado?: number; cuerpo?: unknown; encabezados?: Record<string, string> };
let servidor: Record<string, Respuesta>;
const pedidos = vi.fn<(ruta: string, opciones: RequestInit) => void>();

beforeEach(() => {
  servidor = { '/api/reservas': { cuerpo: [] } };
  pedidos.mockReset();
  vi.stubGlobal('fetch', async (ruta: string, opciones: RequestInit) => {
    pedidos(ruta, opciones);
    const r = servidor[ruta.split('?')[0]!];
    if (!r) throw new TypeError('sin conexión');
    return new Response(r.cuerpo === undefined ? null : JSON.stringify(r.cuerpo), {
      status: r.estado ?? 200,
      headers: r.encabezados,
    });
  });
});
afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

function abrir(ruta = '/') {
  render(
    <MemoryRouter initialEntries={[ruta]}>
      <ProveedorSesion>
        <App />
      </ProveedorSesion>
    </MemoryRouter>,
  );
}

async function ingresar() {
  await userEvent.type(screen.getByLabelText('Correo'), 'ana@example.com');
  await userEvent.type(screen.getByLabelText('Contraseña'), 'Clave-de-prueba');
  await userEvent.click(screen.getByRole('button', { name: 'Ingresar' }));
}

const autorizacion = (n: number) => (pedidos.mock.calls[n]![1].headers as Record<string, string>)['Authorization'];

describe('ingresar', () => {
  test('sin sesión cualquier ruta lleva a ingresar', () => {
    abrir('/contrasena');
    expect(screen.getByRole('heading', { name: 'Ingresa a tu agenda' })).toBeInTheDocument();
    expect(pedidos).not.toHaveBeenCalled();
  });

  test('con credenciales correctas muestra las reservas de hoy usando el token', async () => {
    servidor['/api/auth/login'] = { cuerpo: sesion() };
    servidor['/api/reservas'] = {
      cuerpo: [{ id: '1', clienteNombre: 'Carla Soto', servicioNombre: 'Corte', profesionalNombre: 'Luis', inicio: '2026-12-24T13:00:00Z', fin: '2026-12-24T14:00:00Z', estado: 'CANCELADA' }],
    };
    abrir();
    await ingresar();

    expect(await screen.findByText('Carla Soto')).toBeInTheDocument();
    expect(screen.getByText('Cancelada')).toBeInTheDocument();
    // Una reserva cancelada no cuenta en el resumen del día.
    expect(screen.queryByText(/^1 reserva/)).not.toBeInTheDocument();
    expect(autorizacion(0)).toBeUndefined();
    expect(autorizacion(1)).toBe('Bearer token-1');
    // La sesión no debe sobrevivir al cierre de la pestaña.
    expect(localStorage.length).toBe(0);
  });

  test('muestra el mensaje del servidor cuando las credenciales fallan', async () => {
    servidor['/api/auth/login'] = { estado: 401, cuerpo: { detail: 'Correo o contraseña incorrectos' } };
    abrir();
    await ingresar();

    expect(await screen.findByRole('alert')).toHaveTextContent('Correo o contraseña incorrectos');
  });

  test('explica cuando no hay conexión', async () => {
    abrir();
    await ingresar();

    expect(await screen.findByRole('alert')).toHaveTextContent('No hay conexión');
  });
});

describe('contraseña', () => {
  test('con la contraseña inicial solo se puede cambiarla', async () => {
    sessionStorage.setItem('agenda.sesion', JSON.stringify(sesion({ debeCambiarContrasena: true })));
    servidor['/api/auth/cambiar-contrasena'] = { cuerpo: sesion({ token: 'token-2' }) };
    abrir('/');

    expect(screen.getByRole('heading', { name: 'Crea tu propia contraseña' })).toBeInTheDocument();
    expect(pedidos).not.toHaveBeenCalled();

    const guardar = screen.getByRole('button', { name: 'Guardar contraseña' });
    await userEvent.type(screen.getByLabelText('Contraseña actual'), 'Clave-inicial-1');
    await userEvent.type(screen.getByLabelText('Contraseña nueva'), 'Clave-inicial-1');
    expect(guardar).toBeDisabled();
    await userEvent.clear(screen.getByLabelText('Contraseña nueva'));
    await userEvent.type(screen.getByLabelText('Contraseña nueva'), 'Clave-propia-22');
    await userEvent.click(guardar);

    expect(await screen.findByText('No hay reservas para hoy.')).toBeInTheDocument();
    expect(autorizacion(1)).toBe('Bearer token-2');
  });

  test('una contraseña actual incorrecta no cierra la sesión', async () => {
    sessionStorage.setItem('agenda.sesion', JSON.stringify(sesion()));
    servidor['/api/auth/cambiar-contrasena'] = { estado: 401, cuerpo: { detail: 'Contraseña incorrecta' } };
    abrir('/contrasena');
    await userEvent.type(screen.getByLabelText('Contraseña actual'), 'Equivocada');
    await userEvent.type(screen.getByLabelText('Contraseña nueva'), 'Clave-propia-22');
    await userEvent.click(screen.getByRole('button', { name: 'Guardar contraseña' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Contraseña incorrecta');
    expect(screen.getByRole('heading', { name: 'Cambia tu contraseña' })).toBeInTheDocument();
  });

  test('aplica las mismas reglas que el backend', () => {
    for (const c of ['Agenda-Pyme-', 'Mi perro come pan!', 'Ñandú_veloz_1', 'A-' + 'a'.repeat(70)]) expect(contrasenaSegura(c), c).toBe(true);
    for (const c of ['Corta-Clave', 'sin-mayusculas-1', 'SIN-MINUSCULAS-1', 'SinSimbolos123', 'Solo Espacios 123', 'A-' + 'ñ'.repeat(40)])
      expect(contrasenaSegura(c), c).toBe(false);
  });
});

describe('fin de la sesión', () => {
  test('si el backend rechaza el token vuelve a ingresar y lo explica', async () => {
    sessionStorage.setItem('agenda.sesion', JSON.stringify(sesion()));
    servidor['/api/reservas'] = { estado: 401, encabezados: { 'WWW-Authenticate': 'Bearer error="invalid_token"' } };
    abrir();

    expect(await screen.findByText('Tu sesión terminó. Vuelve a ingresar.')).toBeInTheDocument();
    expect(sessionStorage.length).toBe(0);
  });

  test('se cierra sola al vencer y no se recupera vencida', async () => {
    vi.useFakeTimers();
    sessionStorage.setItem('agenda.sesion', JSON.stringify(sesion()));
    abrir();
    await act(() => vi.advanceTimersByTimeAsync(3_600_001));

    expect(screen.getByText('Tu sesión terminó. Vuelve a ingresar.')).toBeInTheDocument();
    expect(sessionStorage.length).toBe(0);
  });

  test('salir borra la sesión', async () => {
    sessionStorage.setItem('agenda.sesion', JSON.stringify(sesion()));
    abrir();
    await userEvent.click(screen.getByText('Ana'));
    await userEvent.click(screen.getByRole('button', { name: 'Salir' }));

    await waitFor(() => expect(screen.getByRole('heading', { name: 'Ingresa a tu agenda' })).toBeInTheDocument());
    expect(sessionStorage.length).toBe(0);
  });
});
