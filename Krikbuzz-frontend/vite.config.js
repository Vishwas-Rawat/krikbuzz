import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In dev, calls to /api and /ws go to the Spring Boot backend on port 8080.
// So the frontend can use short paths like "/api/matches" and we avoid CORS issues.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/ws': { target: 'ws://localhost:8080', ws: true },
    },
  },
});
