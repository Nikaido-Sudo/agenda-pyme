/** Modo claro u oscuro. Parte con el del equipo; desde que la persona elige, manda su elección. */
export type Tema = 'claro' | 'oscuro';

// Es solo una preferencia visual: por eso puede quedar en localStorage, a diferencia de la sesión.
const CLAVE = 'agenda.tema';
const FONDOS: Record<Tema, string> = { claro: '#ffffff', oscuro: '#0b0c0e' };

export function temaInicial(): Tema {
  try {
    const guardado = localStorage.getItem(CLAVE);
    if (guardado === 'claro' || guardado === 'oscuro') return guardado;
  } catch {
    // Navegador sin almacenamiento: se usa el modo del equipo.
  }
  return window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'oscuro' : 'claro';
}

export function aplicarTema(tema: Tema) {
  document.documentElement.dataset.tema = tema;
  // Color de la barra del navegador en el celular.
  document.querySelector('meta[name="theme-color"]')?.setAttribute('content', FONDOS[tema]);
}

export function elegirTema(tema: Tema) {
  aplicarTema(tema);
  try {
    localStorage.setItem(CLAVE, tema);
  } catch {
    // Sin almacenamiento, la elección dura hasta recargar.
  }
}
