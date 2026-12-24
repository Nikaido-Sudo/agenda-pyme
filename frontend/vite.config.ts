import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: {
    // Solo accesible desde este equipo, igual que el backend y PostgreSQL.
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    // El navegador ve un solo origen: no hace falta abrir CORS en el backend.
    proxy: { '/api': 'http://127.0.0.1:8080' },
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/pruebas/preparar.ts',
    restoreMocks: true,
  },
});
