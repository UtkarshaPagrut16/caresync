import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Vite = development server + production build tool for the React app.
// Port 5173 must match CORS_ALLOWED_ORIGINS in backend/env.properties.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/setupTests.js',
  },
});
