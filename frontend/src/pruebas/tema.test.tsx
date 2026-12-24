import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, expect, test, vi } from 'vitest';
import { BotonTema } from '../componentes/BotonTema';
import { aplicarTema, temaInicial } from '../tema';

const equipoOscuro = (matches: boolean) => vi.stubGlobal('matchMedia', () => ({ matches }));

afterEach(() => {
  vi.unstubAllGlobals();
  delete document.documentElement.dataset.tema;
});

test('la primera vez usa el modo del equipo', () => {
  equipoOscuro(true);
  expect(temaInicial()).toBe('oscuro');
  equipoOscuro(false);
  expect(temaInicial()).toBe('claro');
});

test('desde que la persona elige, manda su elección y no la del equipo', async () => {
  equipoOscuro(true);
  aplicarTema(temaInicial());
  render(<BotonTema />);

  await userEvent.click(screen.getByRole('button', { name: 'Cambiar a modo claro' }));

  expect(document.documentElement.dataset.tema).toBe('claro');
  expect(temaInicial()).toBe('claro');
  expect(screen.getByRole('button', { name: 'Cambiar a modo oscuro' })).toBeInTheDocument();
});

test('ignora un valor guardado que no reconoce', () => {
  equipoOscuro(false);
  localStorage.setItem('agenda.tema', 'otro');
  expect(temaInicial()).toBe('claro');
});
