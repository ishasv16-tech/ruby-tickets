import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In local dev, /api calls go to the Spring Boot app; in Docker, nginx does this.
export default defineConfig({
  plugins: [react()],
  server: { proxy: { '/api': 'http://localhost:8080' } },
});
