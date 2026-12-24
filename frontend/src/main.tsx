import '@fontsource-variable/geist';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router';
import { App } from './App';
import './estilos.css';
import { ProveedorSesion } from './sesion/Sesion';
import { aplicarTema, temaInicial } from './tema';

// Antes de dibujar, para que la pantalla no parpadee en el otro modo.
aplicarTema(temaInicial());

createRoot(document.getElementById('raiz')!).render(
  <StrictMode>
    <BrowserRouter>
      <ProveedorSesion>
        <App />
      </ProveedorSesion>
    </BrowserRouter>
  </StrictMode>,
);
