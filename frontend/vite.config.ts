import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In development the API and the WebSocket endpoint are proxied to the Spring Boot backend,
// so the browser sees one origin, just like behind nginx in Docker.
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: { '@': '/src' },
  },
  define: {
    // sockjs-client expects the Node "global" object.
    global: 'globalThis',
  },
  build: { chunkSizeWarningLimit: 700 },
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/ws': { target: 'http://localhost:8080', ws: true },
    },
  },
});
