import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach } from 'vitest';
import { usarToken } from '../api/cliente';

afterEach(() => {
  cleanup();
  sessionStorage.clear();
  localStorage.clear();
  usarToken(null);
});
