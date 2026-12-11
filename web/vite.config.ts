import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Geliştirmede /api istekleri backend'e gider; böylece CORS gerekmez.
export default defineConfig({
  plugins: [react()],
  server: {
    // Çalıştıran araç PORT verirse onu kullan (5173 başka bir uygulamada olabilir).
    port: Number(process.env.PORT ?? 5173),
    strictPort: true,
    proxy: {
      '/api': {
        target: process.env.BACKEND_URL ?? 'http://localhost:8080',
        rewrite: (path) => path.replace(/^\/api/, ''),
      },
    },
  },
});
